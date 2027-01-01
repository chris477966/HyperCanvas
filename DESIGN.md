---
version: alpha
name: Squeegee Onesheet
description: "A light, poster-led iOS style: flat screen-printed 2:3 one-sheets are the only colour and the only imagery, each limited to two to four inks on coloured stock, with overprinted overlaps and black compressed titles that fill the sheet width. The interface around them is a plain gallery: a cool white room #F3F4F6, or a pastel wall chosen to flatter the poster on show, with near-black #16151A type, square paper edges and one solid ink capsule."
colors:
  primary: "#16151A"
  accent: "#D42F55"
  light:
    canvas: "#F3F4F6"
    wall-periwinkle: "#B4C9F5"
    wall-lagoon: "#BDE3E2"
    wall-mint: "#CDE6D4"
    wall-apricot: "#FFDCAE"
    wall-shell: "#F8D5CB"
    wall-haze: "#CADDEB"
    wall-lilac: "#D3DBFB"
    wall-peach: "#FFD9AE"
    ink: "#16151A"
    secondary: "#16151AA8"
    tick-gone: "#16151A4D"
    rule: "#16151A1F"
    option: "#FFFFFF8C"
    proof-white: "#FFFFFF"
    proof-dark: "#3A3942"
    tab-tint: "#D42F55"
    stock-marigold: "#FFC629"
    ink-tomato: "#F2452B"
    ink-lido: "#1BAFBC"
    ink-orange: "#FF861C"
    ink-baize: "#0C5A45"
    ink-cobalt: "#1F49E0"
    ink-rouge: "#F0386B"
    on-ink: "#FFFFFF"
    shadow-hero: "#16151A42"
    shadow-small: "#16151A1F"
typography:
  poster-title: { fontFamily: SF Pro Compressed, fontSize: 54px, fontWeight: 900, lineHeight: 1.0 }
  page-title: { fontFamily: SF Pro Condensed, fontSize: 36px, fontWeight: 900, lineHeight: 1.2 }
  item-title: { fontFamily: SF Pro Condensed, fontSize: 34px, fontWeight: 900, lineHeight: 1.2 }
  figure: { fontFamily: SF Pro Condensed, fontSize: 32px, fontWeight: 900, lineHeight: 1.2 }
  wordmark: { fontFamily: SF Pro Condensed, fontSize: 28px, fontWeight: 900, lineHeight: 1.2 }
  section: { fontFamily: SF Pro, fontSize: 19px, fontWeight: 700, lineHeight: 1.2 }
  option-value: { fontFamily: SF Pro, fontSize: 18px, fontWeight: 700, lineHeight: 1.2 }
  body: { fontFamily: SF Pro, fontSize: 17px, fontWeight: 400, lineHeight: 1.3 }
  row-title: { fontFamily: SF Pro, fontSize: 17px, fontWeight: 600, lineHeight: 1.2 }
  button: { fontFamily: SF Pro, fontSize: 17px, fontWeight: 600, lineHeight: 1.0 }
  meta: { fontFamily: SF Pro, fontSize: 16px, fontWeight: 400, lineHeight: 1.2 }
  count: { fontFamily: SF Pro, fontSize: 15px, fontWeight: 500, lineHeight: 1.2 }
  caption: { fontFamily: SF Pro, fontSize: 14px, fontWeight: 600, lineHeight: 1.2 }
  label: { fontFamily: SF Pro, fontSize: 13px, fontWeight: 400, lineHeight: 1.2 }
  poster-credit: { fontFamily: SF Pro, fontSize: 7px, fontWeight: 600, lineHeight: 1.2 }
rounded:
  poster: 1.5px
  swatch-bar: 0px
  option: 14px
  pill: 9999px
spacing:
  margin: 20px
  hero-poster-width: 250px
  hero-poster-height: 375px
  carousel-gap: 24px
  wall-gap: 14px
  wall-row-gap: 22px
  wall-caption: 42px
  detail-poster-width: 212px
  proof-width: 66.6px
  proof-gap: 9px
  stack-column-gap: 5px
  stack-gap: 4px
  edition-height: 18px
  swatch-bar-height: 52px
  option-height: 58px
  option-gap: 8px
  round-button: 44px
  cta-height: 54px
---

# Design System: Squeegee Onesheet (iOS)

All dimensions are iOS points (front matter writes `px`; 1px = 1pt). Reference device: iPhone 17 Pro, 402pt wide. Light mode is the only look. Translucent tokens are written as `#RRGGBBAA`. `lineHeight` values are approximate ratios. "SF Pro Compressed" and "SF Pro Condensed" are the system font with its width set to `.compressed` and `.condensed`. Poster measurements are in sheet units on a 200 × 300 grid and scale with the poster; `poster-credit` is 7 sheet units. `poster-title` has no fixed size: it is always scaled to fill its measure, and 54px is roughly what a nine-letter line reaches on the 250pt hero poster.

## 1. Visual Theme & Atmosphere

Squeegee Onesheet is a print shop's wall. Every item in the catalogue has a cover, and every cover is a screen-printed poster: flat ink, hard edges, one witty shape, a title set as wide as the paper. The interface stays out of the way like a gallery fitting — plain walls, small captions, one black button.

The signature move is **printing in layers**. A poster is a sheet of coloured stock plus two to four named inks laid down one at a time. Where two transparent inks cross, they multiply into a third, darker colour. Because the artwork really is built in layers, the detail screen can pull it apart and show each ink as its own proof.

The second idea is **the wall**. When a single item is on show, the entire screen takes a pastel picked for that poster, and it cross-fades as the user swipes. When many items are shown, the wall returns to a neutral cool white so that the posters do not fight it.

**Key Characteristics:**
- 2:3 posters with near-square 1.5pt corners, drawn in flat vector ink, never photographed
- Two to four inks per sheet on coloured or off-white stock, with multiply overprints
- Poster titles in SF Pro Black Compressed capitals, scaled to fill the width exactly
- Interface titles in SF Pro Black Condensed, sentence case, 28–36pt
- Per-item pastel walls for single views; `#F3F4F6` for collections
- One near-black `#16151A` capsule per screen; no coloured buttons
- Limited quantity drawn as a row of fine ticks, one per copy
- Posters double as chart units, thumbnails and navigation

## 2. Color Palette & Roles

### Ink
- **Press black** `#16151A`: all interface text, icons, primary capsule, selected option, remaining ticks.
- **Secondary** — press black 66%: dates, credits, notes, axis letters.
- **Rule** — press black 12%, 0.5pt: between list rows, inset to the text.

### Walls
- **Room** `#F3F4F6` — grids, collections, summaries.
- **Pastel walls** — `#B4C9F5`, `#BDE3E2`, `#CDE6D4`, `#FFDCAE`, `#F8D5CB`, `#CADDEB`, `#D3DBFB`, `#FFD9AE`. Store one with each item. Choose a light, low-saturation tint that differs in hue from the poster's stock, or a much paler relative when the stock is dark or fully saturated.

### Poster recipes (wall / stock / inks in printing order)
| Wall | Stock | Inks |
|---|---|---|
| `#BDE3E2` | blush `#FCDDD3` | tomato `#F2452B`, lido `#1BAFBC`, navy `#122B5C` |
| `#B4C9F5` | marigold `#FFC629` | white `#FFFDF6`, rouge `#F0386B`, black `#17151A` |
| `#CDE6D4` | pink `#F7BAC6` | baize `#0C5A45`, lamp `#FFD84A`, black `#1B1420` |
| `#FFDCAE` | lilac `#CDBDF5` | ember `#FF6B2C`, indigo `#2A1A5E` |
| `#F8D5CB` | sky `#BFE3F2` | field `#37A267`, pine `#123F38`, chalk `#FFF6E4`, red `#EF4030` |
| `#CADDEB` | vermilion `#E6402B` | cream `#FFEBC8`, black `#1D1012` |
| `#D3DBFB` | off-white `#F6F6F1` | cobalt `#1F49E0`, coral `#FF6F50` |
| `#FFD9AE` | forest `#17402F` | pith `#FFF0D6`, orange `#FF861C`, leaf `#6CC26A` |

### Interface accent
- **Rouge** `#D42F55`: the tab-bar tint only.

Contrast: Press black on Room 16.5:1 and on the walls 10.9–13.9:1; Secondary on Room 5.6:1 and on the walls 4.7–5.2:1; white on Press black 18.2:1. Rouge is 4.8:1 on white and 4.4:1 on Room. Poster titles reach 6.3:1 or more on their stock, except cream on vermilion at 3.5:1, which is acceptable only because the lettering is huge. Poster credits are part of the artwork and unreadable at thumbnail size, so repeat the information as a real caption.

## 3. Typography & Hierarchy

| Role | Font | Size | Weight | Tracking | Use |
|---|---|---|---|---|---|
| Poster title | SF Pro Compressed | Fit to width | 900 | 0 | Capitals, one or two lines, each scaled to its measure |
| Page title | SF Pro Condensed | 36pt | 900 | 0 | Collection titles and the detail title |
| Item title | SF Pro Condensed | 34pt | 900 | 0 | Under the hero poster, one line, shrinks to 80% |
| Figure | SF Pro Condensed | 32pt | 900 | 0 | Serial number, followed by a 15pt total |
| Wordmark | SF Pro Condensed | 28pt | 900 | 0 | App name on the showing screen |
| Section | SF Pro | 19pt | 700 | 0 | Headings within a summary |
| Option value | SF Pro | 18pt | 700 | 0 | Second line of an option tile |
| Body | SF Pro | 17pt | 400 | 0 | Description, line spacing 2; hero date line |
| Row title / button | SF Pro | 17pt | 600 | 0 | List rows, primary capsule |
| Meta | SF Pro | 16pt | 400 | 0 | Trailing text on title baselines, credits |
| Count | SF Pro | 15pt | 500 | 0 | Line under the edition ticks |
| Caption | SF Pro | 14pt | 400–600 | 0 | Wall captions, ink names, row notes |
| Label | SF Pro | 13pt | 400–700 | 0 | Month letters, swatch names and shares |
| Poster credit | SF Pro | 7 units | 600 | 0 | Small line inside the artwork |

Principles: compressed capitals belong to the paper and condensed sentence case belongs to the interface; never swap them. There is no middle ground between the black titles and the regular-weight text. Numbers use monospaced digits. A date, a time and a length can share one line, separated by commas.

## 4. Component & Surface Craft

- **Poster sheet**: 2:3, stock fill edge to edge, 1.5pt radius, no border. Hero shadow press black 26% / radius 16 / y 12; small posters 12% / radius 5 / y 3.
- **Poster composition**: 12-unit margins. One motif built from circles, wedges, bands or straight bars fills about two thirds of the sheet. The title takes the top or the bottom, set to 176 units wide; when it breaks in two, each line is fitted separately so sizes contrast. Two tiny credit texts sit at opposite margins on one line. Give the picture one joke: a repeated shape with a single odd one out, or an outline that reads as two things.
- **Ink rules**: solid fills only — no gradients, textures or strokes in extra colours. Knock shapes out to reveal the stock. Mark at most one ink per poster as transparent and blend it with multiply; usually print the darkest ink last.
- **Proof**: the same artwork with a single ink on white, 66.6 × 100pt. Pale inks (white, cream) print on `#3A3942` instead so they remain visible. Beside it, a 16pt ink disc over its name.
- **Edition ticks**: 18pt high, one vertical line per copy, each 55% of its step wide. Remaining copies are full-height press black at the right; taken ones are half-height at 30%, bottom-aligned. State the count in words 7pt below.
- **Primary capsule**: 54pt, press black, white 17pt semibold label, full width, no shadow, no icon. Name the item and price in the label.
- **Option tile**: 58pt high, 14pt radius, equal widths, 8pt apart; a 14pt line over an 18pt bold line. Idle = white 55%; selected = press black with white text.
- **Swatch bar**: 52pt square-cornered blocks 3pt apart, width proportional to share, with name and percentage left-aligned beneath.
- **List row**: 44 × 66pt poster, 14pt gap, 17pt title over 14pt note, trailing 32pt serial figure. 8pt vertical padding.
- **Chrome**: 44pt interactive Liquid Glass circles with 18pt semibold outline glyphs; the system glass tab bar tinted Rouge.

## 5. Layout, Spacing & Rhythm

- Side margin is 20pt everywhere. Posters sit straight on the wall with no cards, frames or panels.
- Single view: wordmark row, a centred 250 × 375pt poster with neighbours peeking at both edges, then left-aligned title, date line, ticks (16pt below), count and capsule. About 42pt of the previous and next poster stays visible.
- Poster wall: each block pairs one large poster with a column of two small ones, 14pt apart, and the next block mirrors it. Captions occupy a fixed 42pt under every poster. To align both bottoms, small width = (available − ⅔ × (caption + gap)) ÷ 3, where available = content width − gap; the large one takes the rest. On a 402pt screen that gives about 104pt and 244pt. Blocks are 22pt apart.
- Collection: title with a trailing total, the poster stack 20pt below, then swatch bar and rows, with 24–26pt above each heading.
- Detail: glass buttons; a 212 × 318pt poster with three proofs in a column to its right (18pt gap, 9pt between proofs, matching the poster's full height); title 24pt below; credit, description, options; capsule at the bottom.
- Order posters so that neighbours differ in stock colour.

## 6. Data, Media & Interactive States

- **Carousel**: snaps to centre; off-centre posters shrink to 92%. The wall colour cross-fades over 0.45s and the text below follows the centred item.
- **Ink separation**: tapping a proof reprints the large poster in that ink alone and outlines the proof with a 2pt press-black line. Tapping again restores the full print.
- **Poster stack chart**: 12 columns, 5pt apart; each column piles one real poster (about 26 × 38pt) per item, 4pt apart, from the baseline up. No axis, gridlines or values; letters below, with the current one bold in press black. An empty month stays empty.
- **Scarcity**: shown by ticks and a sentence, never by red badges or countdowns. Low stock looks like fewer dark lines.
- **Selection**: solid press black for options and capsules, an outline for artwork. Never tint or dim a poster to show state.
- **Imagery**: all covers are generated from the ink recipe. If real photography is unavoidable, convert it to two or three flat ink layers first.
- **Accessibility**: label every poster with its title; describe proofs as "show only" plus the ink name.
- **Re-theming**: anything browsed by cover works — records, books, recipes, exhibitions, limited drops. Decide what one tick counts (copies, seats, days), give each item a wall, a stock and two to four named inks, and find its single visual joke. Keep the interface black and white so new covers never clash with it.

## 7. Do's & Don'ts

**Do**
- Build posters from separate ink layers so overlaps and proofs are real.
- Fit poster titles to the full measure.
- Give each item its own wall tint and use it on its single views.
- Repeat key facts outside the artwork in readable text.
- Let posters serve as the chart, the thumbnail and the hero.

**Don't**
- Don't use gradients, grain, bevels or photo textures in a poster.
- Don't exceed four inks on one sheet.
- Don't round posters like app cards or place them inside white panels.
- Don't take button or text colours from the posters.
- Don't put a pastel wall behind a mixed grid.
- Don't set interface titles in capitals or in compressed width.
