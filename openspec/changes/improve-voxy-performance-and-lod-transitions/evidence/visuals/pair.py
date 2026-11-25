"""Place two full render targets and preselected, unscaled crops beside each other."""
import argparse
import hashlib
import json
from pathlib import Path

from PIL import Image, ImageDraw

CROPS = {
    'bridge': {'near-deck':(950,550,1370,800),'middle-rail':(782,455,894,550),
               'far-abutment':(704,411,796,502),'woodland':(178,180,764,443)},
    'observer': {'tree-line':(272,824,735,981), 'tree-island':(520,694,938,898),
                 'far-island':(739,462,1177,609)},
    'control': {'facade':(891,327,1278,900),'bookshelf':(1282,466,1532,692),'trees':(670,718,853,935)},
    'near-motion': {'facade':(900,350,1230,790)},
    'tower-traverse': {'windows':(882,442,1066,607)},
}


def comparison(scene, paths, labels, directory):
    directory.mkdir(parents=True,exist_ok=True)
    sources = []
    pictures = []
    for path,label in zip(paths,labels):
        with Image.open(path) as img:
            if img.size!=(1920,1080):
                raise ValueError(f'{path} has size {img.size}')
            pictures.append(img.convert('RGB'))
        with path.open('rb') as src:
            sources.append({'path':str(path.resolve()),'label':label,'sha256':hashlib.file_digest(src,'sha256').hexdigest()})
    boxes = {'full':(0,0,1920,1080),**CROPS[scene]}
    for label,box in boxes.items():
        width,height = box[2]-box[0],box[3]-box[1]
        plate = Image.new('RGB',(width*2,height+22),'#17232f')
        draw = ImageDraw.Draw(plate)
        for i,picture in enumerate(pictures):
            plate.paste(picture.crop(box),(i*width,22))
            draw.text((i*width+3,3),labels[i],fill='white')
        plate.save(directory/f'{label}.png')
    (directory/'sources.json').write_text(json.dumps({'scene':scene,'sources':sources,'boxes':boxes},indent=2)+'\n',encoding='utf8')


if __name__=='__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('scene',choices=CROPS)
    parser.add_argument('before',type=Path)
    parser.add_argument('after',type=Path)
    parser.add_argument('directory',type=Path)
    parser.add_argument('--labels',nargs=2,required=True)
    args = parser.parse_args()
    comparison(args.scene,[args.before,args.after],args.labels,args.directory)
