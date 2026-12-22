# Parts and sources

Where the starting values in `app/src/main/assets/suspension-catalog.json` come from. Clicks are counted out from
fully closed (turned fully clockwise). Where no source gives a value, the app shows "not published" or "—" and does
not make one up.

## Fork pressure: FOX charts

FOX prints a pressure chart by rider weight in each fork manual. The 36 and 2026 38 charts have a standard
**FLOAT** column and an **E-Bike+** column, which is 5–10 psi higher. Each chart row in the catalog has `psi`
(standard) and `psi_ebike` (E-Bike+). The rider's Bike type (Bike or E-bike, in Rider and bike) picks the column.

- **36 (2026 and 2027 manuals, same chart):** FLOAT 66–117 psi, E-Bike+ 71–120 psi for 120–250 lb.
- **38, 2026:** FLOAT 72–123 psi, E-Bike+ 81–132 psi. Max 140 psi.
- **38, 2027:** one "FLOAT / E-Bike+" column, 54–104 psi. It runs 18–28 psi lower than the 2026 fork.
- **AWL HD / AWL HD Sport:** an e-bike fork with one column, 71–120 psi. Max 120 psi.

The catalog had only the E-Bike+ values until 2026-12-21, because it came from an e-bike app (ZevoSync).

Manuals: [36 2026](https://tech.ridefox.com/bike/owners-manuals/3089/fork--2026-36mm),
[36 2027](https://tech.ridefox.com/bike/owners-manuals/3164/fork--2027-36mm),
[38 2026](https://tech.ridefox.com/bike/owners-manuals/3103/fork--2026-38mm),
[38 2027](https://tech.ridefox.com/bike/owners-manuals/3166/fork--2027-38mm),
[AWL 2026](https://tech.ridefox.com/bike/owners-manuals/3101/fork--2026-awl-or-awl-sport-and-awl-hd-or-awl-hd-sport).

- **34 FLOAT and 34SL (2026 and 2027 manuals, same chart):** 64–120 psi for 120–250 lb. Max 120 psi.
- **34 Rhythm (same manuals):** 58–114 psi. Max 120 psi.
- **40 (2026 and 2027 manuals, same chart):** FOX prints a range per 30–40 lb (52–64, 64–76, 76–87, 87–101 psi). The app
  draws straight lines through the ends of those ranges and reads them every 10 lb: 54–99 psi. Max 120 psi.

None of these has an E-Bike+ column. Manuals: [34 2026](https://tech.ridefox.com/bike/owners-manuals/3104/fork--2026-32mm-34mm),
[34 2027](https://tech.ridefox.com/bike/owners-manuals/3162/fork--2027-32mm-34mm),
[34SL 2026](https://tech.ridefox.com/bike/owners-manuals/3087/fork--2026-34sl),
[34SL 2027](https://tech.ridefox.com/bike/owners-manuals/3163/fork--2027-34sl),
[40 2026](https://tech.ridefox.com/bike/owners-manuals/3102/fork--2026-40mm),
[40 2027](https://tech.ridefox.com/bike/owners-manuals/3167/fork--2027-40mm).

## Fork pressure and rebound: Marzocchi

FOX owns Marzocchi and hosts its guides. Each prints pressure and rebound by rider weight, 120–250 lb, 15–20% sag, 120 psi maximum
(Z2 E-Bike+ 140) and 40 psi minimum for the Z1, which the app uses for all of them. Rebound goes from 13 clicks out for
the lightest rider to 1 for the heaviest (Z2 13 to 2, Z2 E-Bike+ 10 to 1); no guide gives the number of clicks on the knob.

- **Bomber Z1:** 55–106 psi. The [tuning guide](https://tech.ridefox.com/img/help/page2836-KNVM/inline/605-00-256_RevB_DJ-Z1_TuningGuide.pdf)
  for the GRIP fork and the [owner's guide](https://cdn.shopify.com/s/files/1/0618/4989/5143/files/605-00-311_REV_B_-_Marzocchi_BOMBER_Z1_Owners_Guide.pdf)
  for the RAIL fork (2024 on) have the same numbers.
- **Super Z:** 54–104 psi, from the [Bomber Z owner's guide](https://cdn.shopify.com/s/files/1/1640/5435/files/605-00-323_REV_A_-_Marzocchi_BOMBER_Z_Fork_Owners_Guide.pdf).
  That guide is on a shop's file server and not on FOX's site, so the app has no manual link for this fork.
- **Bomber Z2:** 58–114 psi, and a column of its own for the E-Bike+ version, 65–126 psi
  ([guide](https://tech.ridefox.com/img/help/page2836-KNVM/inline/605-00-237-%20RevA_Z2_TuningGuide.pdf)). The two are separate parts in the app.

The compression lever of these forks turns from open to firm without clicks, so the app has two positions for it.

## Fork pressure and rebound: RockShox

RockShox prints pressure by rider weight and fork travel, and its TrailHead site has the formula behind the chart. The
catalog stores that formula as lines over weight for each group of travels (`by_weight`, read 2026-12-22 from the
`tuneModels` data on each fork's TrailHead tuning page). A test compares it with values from RockShox's printed charts:
every pressure is within 1 psi. The app uses the lines from 80 to 260 lb and holds the end value outside that.

- **E-bike:** the chart says "E-Bikes add 10 psi" (`ebike_psi`). Rebound does not change.
- **Rebound:** clicks out from fully closed, by weight and travel, at most 17.
- **Compression:** RockShox starts both dials in the middle, which it marks 0 on the newer parts. The app counts from
  closed, so the middle is HSC 2 and LSC 7 clicks out.
- **Sag:** the manual sets these forks by the chart and not by sag, and gives 20–30% as the general range. The app's
  target is 20%.
- **2027 ZEB and Lyrik** have the Linear XL air spring, with pressures about twice those of the earlier forks.
- **Pike:** the 2023–2024 chart is 5 psi lower than the 2025–2027 one. The Ultimate has an entry for each; the Select and Base
  did not change model code, so they have one entry with the newer chart.

- **Select, Base, Psylo and Domain** (added 2026-12-22) use the same data. RockShox starts their compression dial fully
  open and gives no number of clicks for it or for rebound, so the app shows "—" for compression and draws no scale.
- **Psylo Gold:** TrailHead still has the pressures of the 2025 chart. The 2026 and 2027 charts are 20–25 psi higher, and
  the app uses those. The Psylo Silver at 130 mm also follows the printed chart; TrailHead is up to 5 psi lower.

The new forks were compared with the newest printed chart at six weights and every travel: all within 1 psi.

Maximum pressure: ZEB 148 psi and Lyrik and Pike 163 psi (DebonAir+), 300 psi for Linear XL, Domain 148, Psylo Gold 194, Psylo Silver 250. The 2024 chart gives the
Pike 194 psi at 120 mm; the app keeps 163 for every travel.

Sources: the front suspension specification sheets for 2024 to 2027, the
[suspension manual](https://docs.sram.com/en-US/publications/5ODr3E6BhL1uWDnWhq4ATB) and the TrailHead page linked
from each part. The 2023 model year is included because TrailHead lists the same model codes; its own sheet was not
checked.

## Shock pressure

FOX publishes no chart for its rear shocks: "Start by setting the shock air pressure (psi) to match your body weight
in pounds", then set sag to 25–30%. It gives no e-bike difference. Every FOX shock in the catalog uses that rule
(`psi_rule: weight`). The Float X Factory used to carry a frame maker's table (Amflow's); that was removed, because
the right pressure depends on the frame's leverage, which the app does not know. The sag measurement is what sets
the final pressure.

Starting rebound by air pressure (`rebound_by_psi`) is FOX's table from the FLOAT X manual
([2026](https://tech.ridefox.com/bike/owners-manuals/3098/shock--2026-float-sl-and-float-x)); the Float X Factory
uses the same table as the Float X Performance.

RockShox gives the same pressure rule (rider weight with gear in lb as psi) with 30% sag, ±5%. Starting rebound is
TrailHead's formula: fully open at 80 lb, 1 click out at 320 lb, a straight line between, with 15 lb added for an e-bike.
Compression starts in the middle, 2 clicks out. The maximum is 360 psi: it is printed on the Super Deluxe and Deluxe stickers
and in the manual for the Vivid. For a stroke of 67.5–75 mm, or with 5 or 6 Bottomless Tokens, the maximum is 300 psi: the
[2024 Vivid service manual](https://www.sram.com/globalassets/document-hierarchy/service-manuals/rockshox/rear-suspension/2024-vivid-service-manual.pdf)
and the suspension manual's table for the 2027 Vivid both say so. The suspension manual's table for the 2024–2026 Vivid prints 360 psi for
every row; the app uses the lower number for all of them.

The RCT, RT and R versions have no rule of their own on TrailHead. The app assumes the Ultimate's rule for pressure and rebound where
the number of rebound clicks is known (Super Deluxe, Vivid). The Deluxe has no published count, so its rebound shows "—".

The Marzocchi Bomber Air uses rider weight in lb as psi, 25–30% sag and a 350 psi maximum. Its rebound table by air pressure is the same as FOX's
([guide](https://tech.ridefox.com/img/help/page2836-KNVM/inline/605-00-269_REV_A%202022%20Marzocchi%20Bomber%20Air%20Shock%20Owners%20Guide%20Rev%20A_FINAL.pdf)).

## Volume spacers and Bottomless Tokens

`spacers` in the catalog has the maker's maximum by fork travel or shock stroke and, for forks, the factory count. A new bike
starts with the factory count; a shock starts at "not set", because the bike maker chooses what goes in it. A size without a
published limit has no spacer setting in the app: the FOX Float at 70 and 75 mm and the Float X2 at 45 mm.

| Fork | Factory / maximum by travel (mm) |
|---|---|
| FOX 36 | 160: 1/6, 150: 2/7, 140: 4/8. E-Bike+: 3, 4 and 4 from the factory |
| FOX AWL HD Sport | 160: 3/6, 150: 4/7, 140: 4/8, 130: 5/9 |
| FOX 34 FLOAT | 140: 1/5, 130: 2/5, 120: 3/6 |
| FOX 34 Rhythm | 150: 0/4, 140: 0/4, 130: 1/5, 120: 2/5 |
| FOX 34SL | 130: 1/4, 120: 2/5, 110: 3/5 |
| FOX 38, 2026 manual | 180: 1/4, 170: 2/5, 160: 3/6, 150: 4/6. E-Bike+: one more from the factory |
| FOX 38, 2027 | 180: 1/4, 170: 1/5, 160: 2/6. E-Optimized: 2, 2 and 3 from the factory. 10 cc and 5 cc spacers counted together |
| FOX 40 | 203: 2/5, 190: 3/7 |
| Marzocchi Super Z | 190: 0/4, 180: 1/5, 170: 2/6, 160: 3/7, 150: 4/8 |
| Marzocchi Z1 | 180: 1/5, 170: 1/6, 160: 2/7, 150: 3/7, 140: 4/8, 130: 5/8 |
| Marzocchi Z2 | 150: 0/4, 140: 0/4, 130: 1/5, 120: 2/5, 110: 3/6, 100: 4/6. E-Bike+: 2, 3, 4, 4, 5 and 6 from the factory |
| ZEB 2023–2026, ZEB Base 2027 | 150: 2/5, 160: 1/5, 170: 1/4, 180: 0/4, 190: 0/4 |
| ZEB 2027 (Linear XL) | 150: 1/5, 160: 1/4, 170: 0/4, 180: 0/3 |
| Lyrik 2023–2026, Lyrik Base 2027 | 140: 1/5, 150: 0/5, 160: 0/5 |
| Lyrik 2027 (Linear XL) | 140: 1/5, 150: 0/4, 160: 0/4, 170: 0/3 |
| Pike | 120: 1/6, 130: 0/6, 140: 0/5 |
| Psylo Gold / Psylo Silver | 0/2 / 1/2 at every travel |
| Domain Gold | 150: 2/3, 160: 2/3, 170: 1/3, 180: 0/3 |

These come from the manuals and specification sheets linked above. The ZEB numbers are for DebonAir+; the Dual Position Air version of
the 2023–2026 ZEB has 2 from the factory at 160 mm, 1 at 170 mm and 0 at 180 mm, with the same maximums.

| Shock | Maximum |
|---|---|
| FOX Float X | Total size, by stroke: 1.1 in³ to 52.5 mm, 1.0 to 60, 0.9 at 62.5, 0.8 to 67.5, 0.7 at 70, 0.6 at 72.5, 0.5 at 75 ([chart](https://tech.ridefox.com/img/help/page1147-Z52T/inline/605-01-321_REV_A%20Instruction%20FLOAT%20X%20Volume%20Spacer%20Installation_FINAL.pdf)). That is for a shock with an MCU bumper; FOX's chart without one goes up to 0.2 in³ higher |
| Marzocchi Bomber Air | The same numbers in its own [chart](https://cdn.shopify.com/s/files/1/1640/5435/files/605-01-348_REV_A_Instruction-_BOMBER_AIR_Volume_Spacer_Installation_FINAL.pdf) |
| FOX Float (2024 and later) | 0.9 in³ to 60 mm, 0.8 at 62.5, 0.7 at 65 ([chart](https://tech.ridefox.com/img/help/page2982-6HL2/inline/605-01-351_REV_A_2024%20FLOAT%20Air%20Volume%20Tuning%20Kit%20-%20FINAL2%201.pdf)) |
| FOX Float X2 (2026 on) | 16 cc for 47.5–65 mm, 20 cc for 67.5–75 mm, in 1 cc and 2 cc spacers ([parts page](https://tech.ridefox.com/bike/parts-drawings/3052/float-x2-part-information)) |
| RockShox Super Deluxe 2023–2026, Deluxe | 0–4 tokens ([service manual](https://www.sram.com/globalassets/document-hierarchy/service-manuals/rockshox/rear-suspension/2023-super-deluxe-service-manual.pdf)). Not in the app: the negative volume token and the extra tokens of the optional Linear XL air can |
| RockShox Super Deluxe 2027 | One O-ring token in a numbered position: 0–4 to 45 mm, 0–5 to 55 mm, 0–6 to 65 mm (suspension manual) |
| RockShox Vivid | 0–4 tokens to 45 mm, 0–6 for 47.5–65 mm, 0–4 for 67.5–75 mm |

## Dials

| Part | Adjusters |
|---|---|
| 36 / 38 GRIP X2 (Factory) | High-speed compression 8 clicks; low-speed compression 18 (16 on earlier 36s); high-speed rebound 8; low-speed rebound 16. Start: HSC 5, LSC 10 out |
| 36 GRIP (Performance) | 3-position lever (Open, Medium, Firm) with fine steps between; rebound |
| 34 FLOAT GRIP, 34 Rhythm GRIP | As the 36 GRIP |
| 34SL GRIP SL | 3-position lever; rebound 17 clicks |
| 34SL GRIP X | HSC 15, LSC 16, rebound 17 clicks. Start: HSC and LSC 10 out each (2026 manual), 5 out each (2027 manual) |
| 40 GRIP X2 | HSC 8, LSC 16, HSR 8, LSR 16. Start: HSC 5, LSC 10 out |
| 40 GRIP | Compression knob, start 4 out; rebound. FOX gives no click count for either |
| AWL HD Sport, RAIL 2.0 | Compression lever that turns from Soft to Firm (the manual's text calls Soft "Open"); rebound |
| FLOAT X Factory | 2-position lever (Open, Firm); low-speed compression; rebound |
| FLOAT X Performance | 2-position lever; rebound 16 clicks |
| FLOAT Performance | 2-position lever; rebound 12 clicks |
| FLOAT Rhythm | Rebound only; FOX publishes no manual, so no click count or starting point |
| FLOAT X2 (2026 on) | HSC 8, LSC 16, HSR 8, LSR 16, optional lever; starting clicks for all four by air pressure |
| ZEB, Lyrik, Pike Ultimate and Select+ (Charger 3, 3.1, 3.2 RC2) | HSC 5 positions (4 clicks), LSC 15 (14 clicks), rebound 18 (17 clicks) |
| Super Deluxe Ultimate RC2T | HSC and LSC 5 positions each (4 clicks); rebound 15 (14 clicks; RockShox lists 14–15 before 2027); Threshold lever |
| Vivid Ultimate RC2T | HSC and LSC 5 positions each (4 clicks); rebound 20 (19 clicks); Threshold lever |
| ZEB, Lyrik, Pike Select and Base; Psylo Silver | One compression dial and rebound; no click counts published |
| Psylo Gold, Domain Gold | Compression dial with three positions (Open, Pedal, Firm); rebound, no count published |
| Super Deluxe and Vivid RCT / RT / R | One compression dial (no count published) and lever / lever / neither. Rebound as the Ultimate |
| Deluxe Select+ RT, Select R | Rebound, no count published; lever on the RT |
| Marzocchi Super Z, Z1, Z2 | Compression lever that turns from open to firm; rebound, no count published |
| Marzocchi Bomber Air | Compression dial that turns from open to firm without clicks; rebound 10 clicks ([Flow's test](https://flowmountainbike.com/tests/marzocchi-bomber-air-shock-review/)) |

The GRIP X and GRIP SL click counts are from [Enduro's 2025 damper test](https://enduro-mtb.com/en/fox-fork-gripx2-gripx-gripsl-2025-review/),
not from FOX, and were measured on 2025 forks. Sources give 16 or 18 LSC clicks for the GRIP X2; the 40 uses 16, from
Vital MTB's article on the 2027 fork. The 40's chart prints up to 10 clicks of high-speed rebound for the lightest riders, but
the dial has 8, so the app stops at 8.

RockShox counts positions; the app counts clicks from closed, so its highest number is one lower. TrailHead counts the
same way. The fork's count of 18 is from a search summary of RockShox's support FAQ, which refuses automated reads; it
agrees with TrailHead's limit of 17. On a dial with 4 clicks, Symptoms and the riding styles move one click at a time.

On the RC2T shocks HSC is a 3 mm hex socket and LSC a knob of its own, so the app draws two dials. Rebound is a ring below the
eyelet on the 2023–2026 Super Deluxe and a knob on the 2027 one. The bottom-out adjusters (2027 ZEB and Lyrik Ultimate, Vivid) are not
in the app.

Shapes, from the drawings in the 2026 manuals (checked 2026-12-21): the Float X2 compression adjusters are hex
sockets (HSC 6 mm, LSC 3 mm) and so is its LSR (3 mm), while its HSR is a knob; the GRIP and RAIL levers turn around
the top cap, clockwise for firmer; the Float X rebound knob is on the shock body beside the reservoir. 
### Dial colors

Each dial has the color of the real one (`hue` per adjuster, `air_hue` for the air cap), checked 2026-12-22. On black dials
the scale stays blue for compression and red for rebound, so the two can be told apart.

| Part | Compression | Rebound | Air cap | Seen in |
|---|---|---|---|---|
| FOX GRIP X2, GRIP X (Factory) | HSC blue, LSC black | red | blue | Press photos of the 36 and 38; rebound also in FOX's 40 manual |
| FOX GRIP, GRIP SL, AWL HD RAIL 2.0 | black lever (40 GRIP: black knob) | red | black | Photo of a GRIP SL fork; the others follow it |
| FOX Float X | blue, blue lever | red | black | BikeRadar's photos |
| FOX Float | none, blue lever | red | black | Pictures in FOX's manual; the 2026 manual also shows a black version. No photo found for the air cap |
| FOX Float X2 | HSC blue, LSC black (silver or black in photos) | red | black | Flow's and Enduro's photos; air cap not visible |
| Marzocchi Z1 GRIP | gold lever | black | black | MBR's photo for the lever; the rest not confirmed |
| Marzocchi Super Z, Z1 RAIL, Z2 | black lever | black | black | Not confirmed |
| Marzocchi Bomber Air | gray | red | black | Flow's photos |
| RockShox ZEB, Lyrik, Pike Ultimate and Select+ | black | black | black | sram.com product photos |
| ZEB, Lyrik, Pike Select; Pike Base | black (2027 ZEB and Lyrik: with a blue ring) | black | black | sram.com product photos |
| ZEB, Lyrik Base 2027 | silver with a blue ring | black | black | sram.com product photos |
| ZEB, Lyrik Base 2023–2026 | black | black | black | Not confirmed |
| Psylo, Domain | black with a blue ring | black | black | sram.com product photos |
| Super Deluxe 2023–2026 | HSC silver with a blue ring, LSC black | black | black | sram.com product photos |
| Super Deluxe RCT 2025–2026 | silver with a blue ring | black | black | sram.com product photos |
| Super Deluxe and Vivid RCT 2027 | blue | black with a red edge | black | sram.com product photos |
| Deluxe | none | black with a red edge | black | sram.com product photos |
| Super Deluxe 2027 | HSC blue, LSC gray | black with a red edge | black | sram.com product photos |
| Vivid | HSC blue (silver with a blue ring before 2027), LSC black | black with a red edge | black | sram.com product photos |

Some FOX forks differ: gold 2025 forks in Enduro's photos have a black HSC ring, and a loose GRIP SL damper has a blue
lever. The purple and gray in RockShox's manual are highlights, not the colors of the parts.

Drawings that show where a dial sits (`drawing` in the catalog, `DialLocator.kt`): the Float X, Float X2 and Float are
simplified from the pictures in FOX's manuals (dials, levers and valve in the same places). The fork is a general
shape drawn without a matching FOX picture; the FOX 40 (two crowns) follows
FOX's photos of the fork. The Super Deluxe, Vivid and Deluxe are simplified from sram.com's product photos and the pictures in RockShox's
service manuals (checked 2026-12-22). The Super Deluxe and Vivid are seen from the reservoir side, the view that shows every dial. The
Marzocchi Bomber Air uses the Float X drawing with its gray compression dial, after the picture in its manual. The Float Rhythm uses the Float drawing without the lever; it has no
manual to check that against. The Float X2's optional firm lever is on the far side, so it is not drawn.

Not settled: FOX's current [Float X page](https://ridefox.com/products/my27-fox-floatx-neo) lists 11 LSC and 16 LSR
clicks; the catalog has 10 and 14 for the Float X Factory.

Each part's `manuals` are the maker's own pages. FOX's site answers 200 for any manual address, so check a new link by its
page title, not by the status code. The Float Rhythm and the Marzocchi Super Z have no
manual link.

FOX disagrees with itself in two places: GRIP rebound is listed as 10 clicks but its starting table goes to 13, and
RAIL rebound is listed as 9 clicks but its tables go to 13.

## Travel and stroke

Sag is a share of fork travel or shock stroke, so each bike stores both (Your bike → Fork travel, Shock stroke).
The catalog's `sizes` list the common ones; the first is the default.

## Still to add (Zote task 5cstspri)

Other makers (Öhlins, DVO, Manitou, SR Suntour and more), coil shocks, and RockShox's cross-country forks (SID, Reba, Recon, Judy).
