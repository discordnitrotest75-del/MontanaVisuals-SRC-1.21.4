#!/usr/bin/env python3
"""Verify preserved original assets against the recorded input hashes."""
from pathlib import Path
import hashlib,json
root=Path(__file__).resolve().parents[3]
manifest=json.loads((root/'delivery/PRESERVED-ORIGINAL-ASSETS.json').read_text())
for entry in manifest:
 path=root/entry['path'];actual=hashlib.sha256(path.read_bytes()).hexdigest()
 assert actual==entry['sha256'],f'Original asset changed: {entry["path"]}'
java=root/'project/visuals/src/main/java/dev/montana'
accessory=(java/'cosmetics/AccessoryFeature.java').read_text()
assert 'case "Шарф"->draw(scarf,XMAS,m,v,light);' in accessory,'Original scarf texture route replaced'
assert 'case "Шарф: Север"' in accessory,'Optional scarf variant missing'
config=(java/'core/ConfigManager.java').read_text()
assert 'theme.wallpaper.set("Зимний вечер")' not in config,'Wallpaper choice forcibly migrated'
cosmetics=(java/'modules/Cosmetics.java').read_text()
assert 'дополнительная детализация",false' in cosmetics,'Wing replacement enabled by default'
assert 'mode("Верхняя одежда","Нет"' in cosmetics,'Outerwear enabled by default'
installer=(root/'packaging/Montana.iss').read_text(encoding='utf-8-sig')
assert 'TNewStaticText(Control).Font.Color := $00FFF7EF' in installer,'Near-white installer labels missing'
pages=(root/'project/launcher/src/Pages.cs').read_text(encoding='utf-8-sig')
assert 'VisibleCats = { Game, Accs, Launcher, Storage }' in pages,'Key section still visible'
assert 'activationNav' not in (root/'project/launcher/src/MainForm.cs').read_text(encoding='utf-8-sig'),'Dashboard activation shortcut still visible'
print(f'PASS AssetPreservationTest original_assets={len(manifest)}; original scarf/wing routes; wallpaper choice preserved; additive defaults; readable activation navigation')
