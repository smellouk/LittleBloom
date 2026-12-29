"""Verify bundled resources via GET; use official oEmbed for YouTube availability."""
import argparse
import concurrent.futures
import datetime
import json
import pathlib
import subprocess
import sys
import urllib.parse

ROOT = pathlib.Path(__file__).resolve().parents[1]
CATALOGUES = ROOT / 'shared/src/commonMain/composeResources/files/resources/laryngomalacia'


def check(url):
    parsed = urllib.parse.urlparse(url)
    if parsed.scheme != 'https' or not parsed.netloc:
        return {'url': url, 'error': 'Expected an absolute HTTPS URL'}
    youtube = parsed.hostname in ('youtube.com', 'www.youtube.com', 'youtu.be')
    target = ('https://www.youtube.com/oembed?' + urllib.parse.urlencode({'url': url, 'format': 'json'})) if youtube else url
    result = subprocess.run(
        ['curl', '--location', '--proto', '=https', '--proto-redir', '=https',
         '--silent', '--show-error', '--connect-timeout', '10', '--max-time', '35',
         '--retry', '2', '--user-agent', 'LittleBloom-resource-link-check/1.0',
         '--write-out', '\n%{http_code}', target], capture_output=True, check=False,
    )
    body, _, raw_status = result.stdout.rpartition(b'\n')
    status = raw_status.decode('ascii')
    record = {'url': url, 'checkedVia': target, 'status': status}
    if not result.returncode and status == '403' and not youtube:
        # Sites often refuse GitHub's servers while the page still opens for parents.
        record['blocked'] = 'HTTP 403, check by hand'
    elif result.returncode or status != '200':
        record['error'] = result.stderr.decode(errors='replace').strip() or 'HTTP ' + status
    elif youtube:
        try:
            metadata = json.loads(body)
            record['title'] = metadata['title']
            record['author'] = metadata['author_name']
        except (ValueError, KeyError):
            record['error'] = 'Invalid oEmbed metadata'
    elif not body.strip():
        record['error'] = 'Empty response'
    return record


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--report', type=pathlib.Path)
    args = parser.parse_args()
    catalogues = [json.loads((CATALOGUES / (lang + '.json')).read_text()) for lang in ('en', 'de', 'fr', 'ar')]
    urls = sorted({item['url'] for data in catalogues for section in data['sections'] for item in section['items']})
    with concurrent.futures.ThreadPoolExecutor(max_workers=6) as pool:
        results = list(pool.map(check, urls))
    report = {'checked': datetime.datetime.now(datetime.timezone.utc).date().isoformat(), 'results': results}
    if args.report:
        args.report.write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n')
    for item in results:
        label = 'FAIL' if 'error' in item else 'BLOCKED' if 'blocked' in item else 'OK'
        reason = item.get('error') or item.get('blocked')
        print(label + ' ' + item['url'] + (' — ' + reason if reason else ''))
    return int(any('error' in item for item in results))


if __name__ == '__main__':
    sys.exit(main())
