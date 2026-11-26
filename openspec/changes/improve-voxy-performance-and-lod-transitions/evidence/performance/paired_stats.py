"""Recompute per-flight percentiles and acceptance medians from saved Vulkan presents."""
import argparse
import csv
import gzip
import json
from pathlib import Path
from statistics import median


def measure(folder):
    summary = json.loads((folder / 'summary.json').read_text(encoding='utf-8'))
    raw = folder / 'route-intervals.csv'
    if raw.exists():
        stream = raw.open(encoding='utf-8', newline='')
    else:
        stream = gzip.open(folder / 'route-intervals.csv.gz', 'rt', encoding='utf-8', newline='')
    intervals = []
    last = None
    with stream:
        for row in csv.DictReader(stream):
            start, end = int(row['previous_ns']), int(row['present_ns'])
            if end <= start or (last is not None and last != start):
                raise ValueError(f'{folder}: non-contiguous present interval')
            last = end
            intervals.append(end - start)
    if len(intervals) != summary['frame_intervals']:
        raise ValueError(f'{folder}: frame count differs from the recorded summary')
    intervals.sort()
    seconds = sum(intervals) / 1e9
    n = len(intervals)
    long_frames = sum(t > 50_000_000 for t in intervals)
    return {
        'trial': folder.name, 'chunks': summary['radius_chunks'], 'intervals': n,
        'flight_seconds': seconds,
        'p95_ms': intervals[(95 * n + 99) // 100 - 1] / 1e6,
        'p99_ms': intervals[(99 * n + 99) // 100 - 1] / 1e6,
        'within_16_7_pct': 100 * sum(t <= 16_700_000 for t in intervals) / n,
        'within_33_3_pct': 100 * sum(t <= 33_300_000 for t in intervals) / n,
        'over_50_count': long_frames, 'over_50_per_min': long_frames * 60 / seconds,
        'peak_gpu_mib_full_process': summary['gpu_total_peak_mib_full_process'],
        'uninterrupted': summary['uninterrupted_presentation'],
    }


def aggregate(baseline, candidate, chunks):
    groups = [[r for r in runs if r['chunks'] == chunks] for runs in (baseline, candidate)]
    metrics = ('p95_ms', 'p99_ms', 'over_50_per_min', 'within_16_7_pct', 'within_33_3_pct')
    medians = [{key: median(r[key] for r in runs) for key in metrics} if runs else {} for runs in groups]
    result = {'baseline': groups[0], 'candidate': groups[1],
              'baseline_medians': medians[0], 'candidate_medians': medians[1]}
    if any(len(runs) < 3 for runs in groups) or any(not r['uninterrupted'] for runs in groups for r in runs):
        result['frame_time_status'] = '待验证'
        return result
    base, new = medians
    passed = {
        'p95': new['p95_ms'] <= base['p95_ms'] * (1.05 if chunks == 48 else .90),
        'p99': new['p99_ms'] <= base['p99_ms'] * 1.05,
        'long_frames': new['over_50_per_min'] <= base['over_50_per_min'] + 1,
    }
    result.update(criteria=passed, frame_time_status='通过' if all(passed.values()) else '未通过')
    return result


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--base', required=True, nargs='+', type=Path, help='valid baseline trial directories')
    parser.add_argument('--candidate', required=True, nargs='+', type=Path, help='valid candidate trial directories')
    args = parser.parse_args()
    directories = args.base + args.candidate
    if len({path.resolve() for path in directories}) != len(directories):
        parser.error('Count each trial once')
    baseline = [measure(path) for path in args.base]
    candidate = [measure(path) for path in args.candidate]
    print(json.dumps({n: aggregate(baseline, candidate, n) for n in (48,128,256)}, indent=2, ensure_ascii=False))
