"""Build the offline, paged GeoNames catalogue. Python 3.10+, no network or packages.
Download CN.zip, cities15000.zip, countryInfo.txt and admin1CodesASCII.txt from
https://download.geonames.org/export/dump/ into a directory outside the repository.
Run python tools/build_places.py DIRECTORY. GeoNames CC BY 4.0, see assets/places.txt.
"""
import gzip
import hashlib
import itertools
import re
import struct
import sys
from pathlib import Path
from zipfile import ZipFile

source = Path(sys.argv[1])
target = Path(__file__).resolve().parents[1] / 'assets'
target.mkdir(exist_ok=True)
hashes = {}

def file(name):
    path = source / name
    hashes[name] = hashlib.sha256(path.read_bytes()).hexdigest()
    return path

def records(name):
    with ZipFile(file(name + '.zip')) as src, src.open(name + '.txt') as stream:
        for raw in stream:
            if name == 'CN' and not (b'\tADM' in raw or b'\tPPLA' in raw or b'\tPPLC' in raw):
                continue
            yield raw.decode('utf-8').rstrip('\r\n').split('\t')

def table(name):
    for line in file(name).read_text(encoding='utf-8').splitlines():
        if line and not line.startswith('#'):
            yield line.split('\t')

# Labels supplement absent Chinese aliases and flag historical entries. The original
# identifier, Latin name and administrative hierarchy remain available for review.
fix = dict(pair.split(':') for pair in """
1279813:畹町市（旧） 1279969:索县 1529450:和硕县 1529474:和静县 1784840:昭通地区（旧）
1788532:信阳地区（旧） 1790730:下关市（旧） 1796131:商丘县（旧） 1796133:商丘地区（旧）
1799613:南阳县（旧） 1802268:龙岩市（旧） 1803588:临沧县（旧） 1803665:丽江纳西族自治县（旧）
1806069:椒江市（旧） 1808389:衡水市（旧） 1815075:郴县（旧） 1815759:常德县（旧）
1815760:常德市（旧） 1817964:安顺县（旧） 7576176:鱼峰区 7576177:城中区 7576180:柳北区
7576952:张桥 7576953:郭猛 7601808:毛集 7626688:辉腾锡勒 7870611:沙依巴克区
8617184:阿拉善左旗 8617187:额济纳旗 8617227:阿拉善右旗 9972733:康县 10301949:东川区
11154474:新邵县 11205514:安州区 11288134:景东彝族自治县 12746458:西陵区 12746797:中牟县
12746798:洋浦经济开发区 12746883:彭泽县 12746895:寿王坟镇 12746897:建三江
12746904:张家港市 12908661:富拉尔基区 1803593:临安区 1810840:富阳区 6607383:下城区（旧）
6607384:江干区（旧） 1850147:东京 1880252:新加坡 5128581:纽约 2643743:伦敦 2988507:巴黎
1819729:香港 1821274:澳门 1668341:台北 1835848:首尔 1853909:大阪 1857910:京都
""".split())

def chinese(row):
    names = [a for a in row[3].split(',') if re.fullmatch('[㐀-鿿]{2,}', a)]
    if row[0] in fix:
        return fix[row[0]]
    if row[7] in ['ADM1', 'ADM2', 'ADM3']:
        endings = ('省','自治区','市') if row[7] == 'ADM1' else (
            ('市','自治州','盟','地区','林区','县') if row[7] == 'ADM2' else ('县','市','区','旗','镇'))
        if row[7] == 'ADM2' and row[2].endswith(' Shi'):
            endings = ('市',)
        n = next((n for n in names if n.endswith(endings)), names[0] if names else row[2])
        return {'思茅市':'普洱市','襄樊市':'襄阳市','铜仁地区':'铜仁市','日喀则地区':'日喀则市',
                '林芝地区':'林芝市','山南地区':'山南市','毕节地区':'毕节市'}.get(n, n)
    return names[0] if names else row[1]

cn = []
seats = {}
for row in records('CN'):
    if row[7] in ('ADM1','ADM2','ADM3'):
        cn.append(row)
    elif row[7] in ('PPLC','PPLA','PPLA2') and row[11]:
        key = tuple(row[10:12])
        if key not in seats or int(row[14]) > int(seats[key][14]):
            seats[key] = row
world = [r for r in records('cities15000') if r[8] != 'CN']
countries = {r[0]: (r[8],r[4]) for r in table('countryInfo.txt')}
regions = {r[0]: r[1] for r in table('admin1CodesASCII.txt')}

# Page 0 contains provinces. Page 1 contains continents. A link is page + label.
# A location is -1 + six Place fields + feature/admin code + alternate names.
pages = [[], []]
def branch(parent, title):
    page = len(pages)
    pages[parent].append([str(page), title])
    pages.append([])
    return page

def location(page, r, name, label):
    point = seats.get(tuple(r[10:12]), r) if r[7] == 'ADM2' else r
    zone = 'Asia/Shanghai' if r[8] == 'CN' else r[17]
    aliases = list(dict.fromkeys(a for a in (r[2], r[1], *r[3].split(',')) if a and a != name
                    and (a in (r[1],r[2]) or re.fullmatch('[㐀-鿿]{2,}',a))))
    pages[page].append(['-1',r[0],name,zone,point[4],point[5],label,r[7],
                        '.'.join([r[8],*r[10:13]]).rstrip('.'),','.join(aliases[:5])])

def grouped(rows, index):
    for key, group in itertools.groupby(sorted(rows,key=lambda r:r[index]),lambda r:r[index]):
        yield key,list(group)

def named(rows):
    return sorted(rows, key=lambda r: (r[2].casefold(), r[0]))

for province in named([r for r in cn if r[7] == 'ADM1']):
    region = chinese(province)
    page = branch(0,region)
    area = [r for r in cn if r[10] == province[10]]
    by_city = {r[11]:r for r in area if r[7]=='ADM2'}
    districts = [r for r in area if r[7]=='ADM3']
    for city in named(by_city.values()):
        title = chinese(city)
        path = region if title == region else region+' · '+title
        children = named([r for r in districts if r[11] == city[11]])
        dest = branch(page,title) if children and title != region else page
        location(dest,city,title[:-1] if title.endswith('市') else title,path)
        for child in children:
            location(dest,child,chinese(child),path+' · '+chinese(child))
    for child in named([r for r in districts if r[11] not in by_city]):
        location(page,child,chinese(child),region+' · '+chinese(child))

continents = {k: branch(1,v) for k,v in zip(('AS','EU','NA','SA','OC','AF','AN'),
             ('亚洲','欧洲','北美洲','南美洲','大洋洲','非洲','南极洲'))
             if any(countries[r[8]][0] == k for r in world)}
for code,rows in sorted(grouped(world,8), key=lambda x:countries[x[0]][1]):
    continent,country = countries[code]
    # @XX markers are localized by the TV's country dictionary on display.
    dest = branch(continents[continent], '@'+code+'   '+country)
    def add(page, group):
        for r in group:
            admin = regions.get(code+'.'+r[10],'')
            name = chinese(r)
            full = ' · '.join(dict.fromkeys(filter(None,['@'+code,admin,name])))
            if r[2] != name:
                full += '  '+r[2]
            location(page,r,name,full)
    if len(rows) <= 70:
        add(dest,named(rows))
        continue
    for state,group in sorted(grouped(rows,10),key=lambda x:regions.get(code+'.'+x[0],'')):
        title = regions.get(code+'.'+state,state or '其他地区')
        page = branch(dest,title)
        group = named(group)
        if len(group) <= 70:
            add(page,group)
        else:
            for i in range(0,len(group),45):
                part = group[i:i+45]
                add(branch(page,part[0][2]+'  –  '+part[-1][2]),part)

# JPC2 pages share small gzip blocks. The page directory holds the offset and
# compressed/raw lengths, then the block's row count, first row and page size.
# A block stores signed IDs (negative for links), latitude and longitude in
# 1/100000 degrees, one byte plane at a time, then six UTF-8 text columns.
# The text columns retain the full administrative code, feature and aliases.
assert all(pages)
assert sum(r[0]=='-1' for page in pages for r in page) == len(cn)+len(world)-31

def coordinate(text):
    n = round(float(text) * 100000)
    if n / 100000 != float(text):
        raise ValueError('Unsupported coordinate precision: ' + text)
    return n

def compact(row):
    if len(row) == 2:
        child, title = row
        return (-int(child), 0, 0, title, '', '', '', '', '')
    _, gid, name, zone, lat, lon, label, feature, admin, aliases = row
    # Substitute two local references only when their expansion is exact.
    assert '\x01' not in label and '\x02' not in label
    label = label.replace(name, '\x01', 1)
    first = aliases.partition(',')[0]
    if first and label.endswith('  ' + first):
        label = label[:-len(first)-2] + '\x02'
    return (int(gid), coordinate(lat), coordinate(lon), name, zone, label, feature, admin, aliases)

def groups():
    block = []
    length = 0
    for page in pages:
        rows = [compact(r) for r in page]
        size = sum(12 + len(('\t'.join(r[3:]) + '\t').encode('utf-8')) for r in rows)
        if size > 65535:
            raise ValueError('Page larger than a block')
        if length + size > 65535:
            yield block
            block, length = [], 0
        block.append(rows)
        length += size
    if block:
        yield block

def pack(rows):
    numbers = b''.join(struct.pack('>iii', *r[:3]) for r in rows)
    planes = b''.join(numbers[i::12] for i in range(12))
    text = b''.join(('\t'.join(r[i] for r in rows) + '\t').encode('utf-8') for i in range(3,9))
    return planes + text

offset = 8 + 14 * len(pages)
blocks = []
with (target/'places.dat').open('wb') as out:
    out.write(struct.pack('>4sI', b'JPC2', len(pages)))
    for group in groups():
        rows = list(itertools.chain.from_iterable(group))
        data = pack(rows)
        compressed = gzip.compress(data, mtime=0)
        first = 0
        for page in group:
            out.write(struct.pack('>I5H', offset, len(compressed), len(data), len(rows), first, len(page)))
            first += len(page)
        blocks.append(compressed)
        offset += len(compressed)
    for compressed in blocks:
        out.write(compressed)
notice = f"""地名数据 © GeoNames，按 CC BY 4.0 许可使用。
https://www.geonames.org/  https://creativecommons.org/licenses/by/4.0/
数据下载 https://download.geonames.org/export/dump/
国内取 CN 的 ADM1 至 ADM3 共 {len(cn):,} 条，省级条目仅用作目录。
其余取 cities15000 中非 CN 的 {len(world):,} 条。共 {len(cn)+len(world):,} 条。
保留 ID、类型、行政码、代表坐标、时区与部分别名，按层级分组，补充和校订部分中文名。
国内采用北京时间，地市优先用行政驻地坐标。旧地名与行政沿革可能有遗漏，不能用作行政区划依据。
源文件 SHA-256
"""
(target/'places.txt').write_text(notice+''.join(h+'  '+n+'\n' for n,h in hashes.items()),encoding='utf-8')
print(len(cn),len(world),len(pages),'pages, max',max(map(len,pages)),'entries,',offset,'bytes')
