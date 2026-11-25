"""Report actual and requested tower sources per leg; optionally make unscaled window crops."""
import argparse
import csv
import itertools
import re
from pathlib import Path


def source(value):
    weight = re.search(r'blend=(\d+)', value)
    if weight:
        return 'b'+weight[1]
    lod = re.search(r'lod=(\d+)', value)
    return 'L'+lod[1] if lod else value


def crop_strip(instance, route, target, rows, output):
    from PIL import Image, ImageDraw
    sheet = Image.new('RGB', (210*len(rows), 245), '#18202a')
    draw = ImageDraw.Draw(sheet)
    for i,row in enumerate(rows):
        index = int(row['index'])
        with Image.open(instance/'screenshots'/f'{route}-{index:06}.png') as frame:
            sheet.paste(frame.crop((882,433,1092,654)), (210*i,24))
        draw.text((210*i+4,4), f"{index} {source(row[target])} Z={float(row['z']):.1f}")
    sheet.save(output)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('tsv', type=Path)
    parser.add_argument('--crops', type=Path)
    args = parser.parse_args()
    with args.tsv.open() as f:
        rows = list(csv.DictReader(f, delimiter='\t'))
    target = '-27656 152 36316'
    if args.crops:
        args.crops.mkdir(exist_ok=True, parents=True)
    for leg,group in itertools.groupby(rows, key=lambda r:r['leg']):
        group = list(group)
        print('leg', leg, 'frames', len(group), 'resident',
              [(s,g[0]['index']) for s,items in itertools.groupby(group,key=lambda r:source(r[target]))
               if (g := list(items))])
        if 'wanted' in group[0]:
            print('  desired plans',len({r['wanted'] for r in group}),
                  'queued frames', sum(r['queued']=='true' for r in group),
                  'in-flight frames',sum(r['token']!='null' for r in group),
                  'max reextract + LOD queue',max(int(r['queued_count']) for r in group))
        raw = [r for r in group if r['raw']=='true']
        if args.crops and leg in ('1','3') and raw:
            samples = [raw[round((len(raw)-1)*i/5)] for i in range(6)]
            crop_strip(args.tsv.parent,args.tsv.stem,target,samples,args.crops/f'leg-{leg}.png')
    if args.crops:
        for i in range(2,len(rows)-1):
            window = rows[i-2:i+2]
            if source(rows[i][target]) != source(rows[i-1][target]) and all(r['raw']=='true' for r in window):
                crop_strip(args.tsv.parent,args.tsv.stem,target,window,args.crops/f"switch-{rows[i]['index']}.png")
