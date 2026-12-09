import argparse
import subprocess
import json
import csv
import os
from pathlib import Path
from typing import Iterable

import requests
import sys
from collections import defaultdict
import unicodedata
import hashlib
import shutil

SERVER_DIR = 'server_jars'
REPORTS_DIR = 'item_reports'


def match_sha1(filename: str | Path, sha1: str, silent_fnf: bool = True) -> bool:
    # 创建一个 SHA-1 对象
    sha1_hash = hashlib.sha1()
    try:
        with open(filename, 'rb') as f:
            # 以二进制模式读取文件，并分块更新哈希（适合大文件）
            for byte_block in iter(lambda: f.read(4096), b""):
                byte_block: bytes
                sha1_hash.update(byte_block)
    except FileNotFoundError:
        if not silent_fnf:
            print(f"文件 '{filename}' 未找到。")
        return False
    except Exception as e:
        print(f"读取文件时出错: {e}")
        return False

    # 获取计算出的 SHA-1 哈希值（十六进制字符串）
    calculated_sha1 = sha1_hash.hexdigest()

    # 比较计算出的 SHA-1 和传入的 SHA-1 是否相等（不区分大小写）
    return calculated_sha1.lower() == sha1.lower()


def mkdir_dummy(dirpath: str | Path) -> None:
    if os.path.exists(dirpath):
        if os.path.isdir(dirpath):
            shutil.rmtree(dirpath)
            print(f"已删除现有目录: {dirpath}")
        else:
            raise ValueError(f"路径 '{dirpath}' 已存在但不是目录，而是一个文件。无法继续。")
    os.makedirs(dirpath)
    print(f"已创建目录: {dirpath}")


def download_server_jar(version: str, base_dirname: str | Path) -> Path:
    base_dir = Path(base_dirname)

    # 获取版本清单
    manifest_url = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
    manifest = requests.get(manifest_url).json()

    # 查找版本元数据URL
    version_meta_url = None
    for entry in manifest["versions"]:
        if entry["id"] == version:
            version_meta_url = entry["url"]
            break

    if not version_meta_url:
        raise Exception(f"找不到版本 {version} 的元数据")

    # 获取server.jar下载URL
    version_meta = requests.get(version_meta_url).json()
    server_url = version_meta["downloads"]["server"]["url"]
    server_sha1 = version_meta['downloads']['server']['sha1']

    # 下载文件
    os.makedirs(base_dir / SERVER_DIR, exist_ok=True)
    jar_path = base_dir / SERVER_DIR / f"server_{version}.jar"

    if match_sha1(jar_path, server_sha1):
        print(f'✅ server.jar 已存在于 {jar_path}')
        return jar_path

    print(f"⏳ 正在下载 {version} 的 server.jar...")
    response = requests.get(server_url)
    with open(jar_path, "wb") as f:
        f.write(response.content)
    print(f"✅ server.jar 已下载到 {jar_path}")

    return jar_path


def generate_item_report(version: str, jar_path: os.PathLike, base_dirname: str | Path) -> Iterable[tuple[str, str]]:
    """生成物品报告"""
    # report_root_dir = os.path.join(REPORTS_DIR, version)
    report_root_dir = Path(base_dirname) / REPORTS_DIR / version
    mkdir_dummy(report_root_dir)
    report_file = report_root_dir / 'reports' / 'items.json'
    report_folder = report_root_dir / 'reports' / 'minecraft' / 'components' / 'item'

    # 执行server.jar生成报告
    print(f"⏳ 生成 {version} 的物品报告...")
    cmd = [
        "java",
        "-DbundlerMainClass=net.minecraft.data.Main",
        "-jar", str(Path(jar_path)),
        "--reports",
        "--output", report_root_dir
    ]
    subprocess.run(cmd, check=True, stdout=subprocess.DEVNULL)

    if os.path.exists(report_file):
        print(f"✅ 报告已生成: {report_file}")
        return _load_whole_file(report_file)
    elif os.path.isdir(report_folder):
        print(f"✅ 报告已生成: {report_folder}")
        return _load_separate_files(report_folder)
    else:
        raise FileNotFoundError('未知的报告格式')


def _get_translation(data: dict) -> str:
    return data["components"]["minecraft:item_name"]["translate"]


def _load_separate_files(report_folder: str | Path) -> Iterable[tuple[str, str]]:
    sub_dirs = os.listdir(report_folder)
    return (
        (filename.removesuffix('.json'), _load_single_file(Path(report_folder) / filename))
        for filename in sub_dirs
    )


def _load_single_file(report_path: str | Path) -> str:
    with open(report_path, "r", encoding='utf8') as f:
        data = json.load(f)
    return _get_translation(data)


def _load_whole_file(report_path: str | Path) -> Iterable[tuple[str, str]]:
    with open(report_path, "r", encoding='utf8') as f:
        data = json.load(f)
    return (
        (item_id.split(":")[1], _get_translation(item_data))
        for item_id, item_data in data.items()
    )


def load_chinese_translations(version: str):
    manifest_url = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
    manifest = requests.get(manifest_url).json()

    # 查找版本元数据
    version_meta_url = next((v['url'] for v in manifest['versions'] if v['id'] == version), None)
    if not version_meta_url:
        print(f"❌ 找不到版本 {version} 的元数据")
        raise Exception(f"Version not found: {version}")

    version_meta = requests.get(version_meta_url).json()
    asset_index_url = version_meta['assetIndex']['url']
    asset_index = requests.get(asset_index_url).json()
    zh_cn_hash = asset_index['objects']['minecraft/lang/zh_cn.json']['hash']
    zh_cn_url = f"https://resources.download.minecraft.net/{zh_cn_hash[:2]}/{zh_cn_hash}"
    return requests.get(zh_cn_url).json()


# ========================
# CSV生成模块
# ========================
def generate_csv(version: str, output_csv: str | Path, base_dir: str):
    """生成中间CSV文件：执行server.jar并处理数据"""
    server_jar = download_server_jar(version, base_dirname=base_dir)

    # 1. 调用server.jar生成物品报告
    items_report = generate_item_report(version, server_jar, base_dirname=base_dir)

    # 2. 获取中文翻译文件
    print("⏳ 正在获取中文翻译文件...")
    try:
        zh_cn_data = load_chinese_translations(version)
        print("✅ 中文翻译文件获取成功")
    except Exception as e:
        print(f"❌ 获取中文翻译文件失败: {str(e)}")
        sys.exit(1)

    # 3. 处理物品报告并生成CSV
    print("⏳ 正在处理物品数据生成CSV...")
    csv_data = []

    for base_id, translate_key in items_report:
        chinese_name = zh_cn_data.get(translate_key, '')

        if chinese_name:
            # 清洗非字母数字字符
            cleaned_name = ''.join(c for c in chinese_name if unicodedata.category(c)[0] in 'LN')
            char_count = len(cleaned_name)
            ##initial = cleaned_name[0].upper() if cleaned_name else '?'
            initial = base_id[0].upper()

            csv_data.append({
                'alphabet': initial,
                'id': base_id,
                'han_num': char_count,
                'chinese_name': chinese_name
            })
        else:
            print(f"⚠ 物品 {base_id} 暂无中文翻译，请等待正式翻译发布")

    # 4. 写入CSV文件
    with open(output_csv, 'w', newline='', encoding='utf-8') as f:
        writer = csv.DictWriter(f, fieldnames=['alphabet', 'id', 'han_num', 'chinese_name'])
        writer.writeheader()
        writer.writerows(csv_data)

    print(f"✅ CSV文件已生成: {output_csv}")
    print("💡 请手动检查并移除CSV中不可用的项目")


# ========================
# 数据包生成模块
# ========================
def load_remove_ids(remove_csv: str | Path) -> set[str]:
    """读取避坑列表（remove.csv）中的物品 ID。"""
    with open(remove_csv, 'r', encoding='utf-8-sig', newline='') as f:
        reader = csv.DictReader(f)
        if 'id' not in (reader.fieldnames or []):
            raise ValueError(f"避坑列表 {remove_csv} 缺少 'id' 列")
        return {row['id'].strip() for row in reader if row.get('id', '').strip()}


def generate_datapack(input_csv, output_dir, remove_csv=None, *, auto_remove=True, allow_spawn_eggs=False):
    """从CSV文件生成数据包

    remove_csv 为 None 且 auto_remove 为真时，会自动使用输入 CSV 同目录下的
    remove.csv；生成前会强制剔除避坑列表中的物品，避免未过滤的 CSV 混入数据包。
    """
    # 1. 读取CSV数据
    try:
        print(f"⏳ 正在读取CSV文件: {input_csv}")
        items = []
        with open(input_csv, 'r', encoding='utf-8-sig', newline='') as f:
            reader = csv.DictReader(f)
            fieldnames = reader.fieldnames or []
            if 'id' not in fieldnames:
                raise ValueError(f"CSV 文件 {input_csv} 缺少 'id' 列")
            has_pinyin = 'pinyin_initial' in fieldnames
            for row in reader:
                items.append(row)
        print(f"✅ 成功读取 {len(items)} 个物品数据")
    except FileNotFoundError:
        print(f"❌ 找不到CSV文件: {input_csv}")
        sys.exit(1)

    # 1.5 强制应用避坑列表（remove.csv）
    if remove_csv is None and auto_remove:
        candidate = Path(input_csv).with_name('remove.csv')
        if candidate.is_file():
            remove_csv = candidate
            print(f"ℹ️ 自动使用同目录避坑列表: {remove_csv}")
    if remove_csv:
        remove_ids = load_remove_ids(remove_csv)
        before = len(items)
        items = [item for item in items if item['id'].strip() not in remove_ids]
        print(f"✅ 已按 {remove_csv} 过滤 {before - len(items)} 个物品（剩余 {len(items)}）")
        leaked = sorted({item['id'] for item in items} & remove_ids)
        if leaked:
            raise ValueError(f"避坑列表过滤后仍有残留物品: {', '.join(leaked[:20])}")

    # 1.6 刷怪蛋检查：原版刷怪蛋均不可在生存模式获得，出现在数据包中通常说明过滤遗漏
    leaked_eggs = sorted(item['id'] for item in items if item['id'].strip().endswith('_spawn_egg'))
    if leaked_eggs and not allow_spawn_eggs:
        raise ValueError(
            f"数据包中仍包含 {len(leaked_eggs)} 个刷怪蛋，请检查 remove.csv 是否遗漏: "
            f"{', '.join(leaked_eggs[:20])}（如确实需要保留，请加 --allow-spawn-eggs）"
        )

    # 2. 创建数据包目录结构
    print("⏳ 正在创建数据包结构...")
    speedabc_dir = os.path.join(output_dir, 'data', 'speedabc', 'tags', 'item')
    hannumspeed_dir = os.path.join(output_dir, 'data', 'hannumspeed', 'tags', 'item')
    vanilla_pinyin_dir = os.path.join(output_dir, 'data', 'vanilla_pinyin', 'tags', 'item')
    os.makedirs(speedabc_dir, exist_ok=True)
    os.makedirs(hannumspeed_dir, exist_ok=True)
    if has_pinyin:
        os.makedirs(vanilla_pinyin_dir, exist_ok=True)

    # 3. 分组物品数据
    speedabc_tags = defaultdict(list)
    hannum_tags = defaultdict(list)
    pinyin_initial_tags = defaultdict(list)

    for item in items:
        # SpeedABC分组 (按首字母)
        letter = item['alphabet'].lower()
        speedabc_tags[letter].append(f"minecraft:{item['id']}")

        # HanNumSpeed分组 (按字数)
        length = item['han_num']
        hannum_tags[length].append(f"minecraft:{item['id']}")

        if has_pinyin:
            pinyin_initial = item['pinyin_initial'].lower()
            if not pinyin_initial:
                raise ValueError('Missing or empty pinyin_initial: ' + ','.join(item))
            pinyin_initial_tags[pinyin_initial].append(f"minecraft:{item['id']}")

    # 4. 生成SpeedABC标签文件
    print("⏳ 生成SpeedABC标签...")
    for letter, ids in speedabc_tags.items():
        # 文件名过滤非法字符
        safe_letter = ''.join(c for c in letter if c.isalnum())
        if not safe_letter:
            safe_letter = 'OTHER'

        file_path = os.path.join(speedabc_dir, f"{safe_letter}.json")
        with open(file_path, 'w', encoding='utf-8') as f:
            json.dump({
                "replace": False,
                "values": sorted(ids)
            }, f, indent=2, ensure_ascii=False)

    # 5. 生成HanNumSpeed标签文件
    print("⏳ 生成HanNumSpeed标签...")
    for length, ids in hannum_tags.items():
        file_path = os.path.join(hannumspeed_dir, f"len_{length}.json")
        with open(file_path, 'w', encoding='utf-8') as f:
            json.dump({
                "replace": False,
                "values": sorted(ids)
            }, f, indent=2, ensure_ascii=False)

    if has_pinyin:
        print("⏳ 生成Vanilla_Pinyin标签...")
        for letter, ids in pinyin_initial_tags.items():
            # 文件名过滤非法字符
            safe_letter = ''.join(c for c in letter if c.isalnum())
            if not safe_letter:
                safe_letter = 'OTHER'

            file_path = os.path.join(vanilla_pinyin_dir, f"{safe_letter}.json")
            with open(file_path, 'w', encoding='utf-8') as f:
                json.dump({
                    "replace": False,
                    "values": sorted(ids)
                }, f, indent=2, ensure_ascii=False)

    print(f"✅ 数据包已生成至: {output_dir}")
    print("💡 注意：请手动添加pack.mcmeta文件以使数据包可用")


# ========================
# 主程序
# ========================
def main():
    parser = argparse.ArgumentParser(description='Minecraft物品分类数据包生成工具')
    subparsers = parser.add_subparsers(dest='command', required=True)

    # generate-csv 命令
    parser_csv = subparsers.add_parser('csv', help='生成中间CSV文件')
    parser_csv.add_argument('version', help='Minecraft版本号，如1.21.6')
    parser_csv.add_argument('output_csv', help='输出的CSV文件路径')
    parser_csv.add_argument('-d', '--base', help='工作目录（默认为当前目录）', default='.')

    # generate-datapack 命令
    parser_datapack = subparsers.add_parser('datapack', help='生成最终数据包')
    parser_datapack.add_argument('input_csv', help='输入的CSV文件路径')
    parser_datapack.add_argument('output_dir', help='数据包输出目录')
    parser_datapack.add_argument('-r', '--remove', metavar='REMOVE_CSV',
                                 help='避坑列表CSV（默认自动使用输入CSV同目录的 remove.csv）')
    parser_datapack.add_argument('--no-remove', action='store_true',
                                 help='不应用 remove.csv 过滤')
    parser_datapack.add_argument('--allow-spawn-eggs', action='store_true',
                                 help='允许数据包中保留刷怪蛋（默认报错）')

    args = parser.parse_args()

    if args.command == 'csv':
        generate_csv(args.version, args.output_csv, base_dir=args.base)
    elif args.command == 'datapack':
        generate_datapack(
            args.input_csv,
            args.output_dir,
            remove_csv=args.remove,
            auto_remove=not args.no_remove,
            allow_spawn_eggs=args.allow_spawn_eggs,
        )


if __name__ == '__main__':
    main()
