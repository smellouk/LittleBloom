"""Generate the Classic catalogue from the packaged iPhone release."""
import hashlib
import json
import plistlib
import sys
from datetime import datetime, timezone
from pathlib import Path

app, ipa = map(Path, sys.argv[1:])
info = plistlib.loads((app / "Info.plist").read_bytes())
version = info["CFBundleShortVersionString"]
site = "https://smellouk.github.io/LittleBloom/"
release = f"https://github.com/smellouk/LittleBloom/releases/download/v{version}/"
privacy = {}
for path in [app / "Info.plist", *app.glob("PlugIns/*.appex/Info.plist")]:
    permissions = plistlib.loads(path.read_bytes())
    privacy.update({k: v for k, v in permissions.items() if k.endswith("UsageDescription")})
entitlements = plistlib.loads(Path("iosApp/iosApp/iosApp.entitlements").read_bytes())
listing = {
    "name": "Little Bloom",
    "bundleIdentifier": info["CFBundleIdentifier"],
    "developerName": "Little Bloom contributors",
    "localizedDescription": "An offline baby journal for families navigating laryngomalacia. Track feeds, sleep and observations, and find learning resources for parents.",
    "iconURL": site + "assets/icon.webp",
    "appPermissions": {"privacy": privacy, "entitlements": sorted(entitlements)},
    "versions": [{
        "version": version,
        "buildVersion": info["CFBundleVersion"],
        "date": datetime.now(timezone.utc).date().isoformat(),
        "minOSVersion": info["MinimumOSVersion"],
        "size": ipa.stat().st_size,
        "sha256": hashlib.sha256(ipa.read_bytes()).hexdigest(),
        "downloadURL": release + ipa.name,
    }],
}
print(json.dumps({"name": "Little Bloom", "website": site, "apps": [listing], "news": []}, indent=2))
