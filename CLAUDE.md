# شوفي مافي: notes for whoever edits this project

Single-page game: everything is in `index.html` (one `<style>`, one `<script>`). `en.html` is the English version: it is **generated**, never edit it (see "Two languages"). It is played on an Android TV with the remote; phones join by QR (PeerJS). UI text is Lebanese Arabic.

## The house animation style ("ستايل محطة 13")

The owner loves the محطة 13 animations. **Every new game or moment uses the same style.** Do not invent another one: use the shared kit (search `fxShow` in `index.html`).

The recipe, always in this order:

1. **Fly** – the thing leaves its real place on the screen and flies to the middle (whoosh).
2. **Suspense** – it shakes, slowly then fast, over a drum roll. Skip it (`ms:0`) for small moments.
3. **Slam** – it opens with a slam, coloured rays and a small screen shake.
4. **Verdict** – big short text, a funny line, a stamp, the right sound (good / bad / mid).
5. **Back** – it flies back to where it came from, and the board changes with a pulse.

| Function | Use it for |
|---|---|
| `fxShow({from,pre,html,tag,big,say,kind,c,ms,hold,stamp,snd,win,done})` | Any reveal. `from` = selector/element/rect it flies from, `pre` = closed look, `html` = opened look, `ms` = suspense, `hold` = time on screen |
| `fxWin(players,{tag,say})` / `fxTWin(k,team)` | Winner of a game (crown) |
| `fxVs(a,b,{tag,say})`, `fxPl(i)` | Two players or teams against each other |
| `fxBanner(icon,big,small,{c,ms,snd})` | New phase or round, does not hide the screen |
| `fxMul(m,{tag,big,say,done})`, `x2B(m)` | A round, a game or a player whose points are multiplied: the show, and the red ×2 badge that stays on the screen |
| `fxTie(teams)`, `fxFig(list)`, `fxNm(players)` | Several winners side by side, the name under each photo |
| `fxPts([[player,before,after]],{card,say,fly,n})`, `wcShow(step)` | What a card did to somebody's points: the number counts from before to after |
| `fxStamp(text,ok,ms)` | Quick yes/no |
| `fxCard(title,small)`, `fxEm(emoji)`, `fxQM`, `fxAvs(list)` | Ready content for `pre`/`html` |
| `fxClear()` | Drop everything (called on tab change; call it when the player already moved on) |
| `M13S.*` | Sounds: `whoosh roll lid slam crash good bad mid cash horn gavel` |

Rules:

- Shows are queued, never block the game, and OK on the remote skips them. Start any clock *after* the show (`done`).
- Timing: small moments 1–1.5 s, a reveal 2–3 s, a game winner up to 5 s. Longer suspense only for finals.
- **There must be time to read** (the owner's rule): `fxShow` never stays shorter than `rdMs(text)`, and so do banners and achievements. `rd:0` only where a fixed timer runs behind the show. Anything longer than one line also stays written on the page until somebody presses.
- **Doubles are never only a small word on top** (the owner's rule): every multiplied round starts with `fxMul`, the clock starts in its `done` (`sdMul` for the engines with rounds), `x2B` stays in the header, and the points land as +100, ×2, +200 (`m` in `boom`).
- **Joint winners appear at the same moment**, photos and names side by side (`fxWin` with more than one player, `fxTie` for teams), never one after the other. The same achievement for several players is one show (the key `g` of `acToast`).
- Funny lines come from a list through `pick('key',[...])`, so they do not repeat until all were used. Write at least 8.
- In a table, points land row by row, then totals count up, then every overtake is shown one at a time (`trAnim`).

## The look: paper collage

There is **one theme**, the paper collage («ورق»). The classic theme was removed on the owner's request: do not bring back a second one. The class `ppr` stays on `body` because the CSS is written on it.

- The paper is clean and warm: the owner does not want the dark dirt ("غبرة سوداء") in it, so no black speckles in new textures, and shadows are brown, light and small.
- Paper: torn cream paper, coloured paper on the top and bottom edges **in the colour of the open game** (dynamic, same `GMX`/`BANX` colours through `--pg --pa --pb --tl`), cut-out letters in the logo. Textures in `img/clg/`, posters `img/clg/p/<key>.webp` (`postImg`), banner objects `img/clg/o/<key>.webp` (`ban`). A new game needs both.
- **No chess and no gambling** in pictures or texts (no pawns, dice, chips, cards for money, casino, lottery). The picture must explain the game. Never use a picture that can be read as something rude or silly.
- Buttons whose colour means something (team, player, right/wrong) keep their colour.
- Entry motion is `tabIn` / `lively`; both are short and off for `m13Calm()`.

## Two languages

The «English / عربي» button is in the top corner (`#lgb`, store `ttLang`). English is a second page, `en.html`, left to right, on the same address, so names, points and used questions are shared.

- After **every** change to `index.html`: `npm i acorn` anywhere, then `NODE_PATH=<that>/node_modules node tools/en/build.js` and commit both files. It prints every text without a translation (`-v` shows them) and exits with 1.
- `tools/en/dict.json`: `all` = translation of a text everywhere, `sect` = translation only inside one declaration (`GMX`, `phoneView`, `HTML`, `CSS`…). `patch.js`: code that differs in English (`patch` = exact replacements with their count, `ov` = whole declarations replaced, `css`). `banks.js`: banks that are written for English, not translated (big words, word grid, letters).
- Ordinary things are in plain English. **Lebanese things stay Lebanese, in chat Arabic** (Shu Fi Ma Fi, Teta, man2oushe, proverbs, songs).
- Put a number and its unit in one text with `${}`, so the translation can order them. Do not glue «و» to a tag.
- `EN` is true in the English page. Pictures with letters have an English copy `-en.webp` (list in `ENP`).
- The phones follow the TV (`ln` in `pushHost`), also in the middle of a session.
- Word games use `lib/words/en.txt`. Android speaks Arabic or English depending on the text (`sayNow`).

## Colours, materials and type

The owner's family said an older look was childish ("ولدية"); the owner liked فرفطها and إنسان حيوان شي best ("mature") and asked for the same everywhere.

- **One warm, evenly lit backdrop colour per game.** The poster, the screen background (`ambDraw`), the panels and the phones all use it. The colours are in `GMX`/`BANX` (first = light, second = deep). `ambTone(colour, luminance)` darkens any colour until text is readable on it: always go through it. No black screens, no neon, no candy colours, no pastel backgrounds.
- **Three materials.** Walnut (`--tl`) = a normal tile. Ivory (`--ivory`) = what is chosen, letters, cards, the clock. Brass (`--brass`) = the main button. Red only as an accent.
- `img/fx/` has the crown for the shows. No glossy black, no dark corners, no toy faces in pictures.
- `banFit` gives the banner the free height of the screen, so the object is seen whole; it never makes the page scroll.
- The TV sends its colour to the phones (`th` in `pushHost`); a phone without it stays on the default rust.
- Player colours are in `PAL` (old saved colours are changed by `PALO`).
- **Type:** Beiruti for titles and numbers, Tajawal for text. Both load `lib/fonts/icons.woff2` for emoji, so every emoji in the interface is a one-colour icon that takes the colour of the text. Write interface emoji **without** the variation selector U+FE0F, otherwise they come out coloured. A new emoji that is not in that font also comes out coloured: add it to the font or pick another.
- **Coloured emoji only when they are the question** (flags, film and song puzzles, pictures, the camera games): the classes `cem emo pic hzface lvo`.
- Small radius (6–14 px), soft shadows (`--lift`, never a hard `0 5px 0` edge), thin brass rays.

## Question banks

- `pick(key,list)` never repeats until the list is used up, and then keeps the most recent half out. Adding questions is the real fix for "we saw this already": keep every bank above 100.
- `S.kid` («كبار / عيلة مع ولاد», players page) decides if the easy questions come (`KIDQ`, `KDRAW`). Default: grown-ups. Use `qList()` and `drawList()`, not `QALL` and `DRAW`.
- «الأقرب» answers must be whole numbers: the TV pad has no decimal point.

## Speed on the TV (it is a weak device)

- Animate only `transform` and `opacity`. No blur, no big masks, no endless animations outside a short show.
- Confetti and sparks are a few elements (`fxBits`, `sparks`, `confetti`) moved by the browser itself, not a canvas: a canvas redrew the whole screen every frame, also behind the shows.
- `--ct` (the readable copy of a colour) is computed only on the rules that change `--c`, never on `.ppr *`: that cost a third of every restyle.
- The start is cut in pieces: page → `tab('gmTab')` → curtain → questions (`QALL()` and `QGR()` are made when first needed). Do not put work back into one long task.
- A canvas that stays on the screen needs `getContext('2d',{willReadFrequently:true})`: Chrome on Android wipes the others when the player leaves the game and comes back (black background), and drawing on them again does not help.
- The paper backdrop is three ready pictures and one colour (`ppE`, `ppDraw`): changing the colour draws nothing. Do not go back to a canvas there. The banner paper in the colour of the game (`--sg`) is made once per colour, when the TV is idle (`ppStrip`, `ppWarm`).
- On the home page, moving between posters changes only the backdrop; the colours on `body` follow when the player stops (`ambBody`), because they restyle the whole page.
- A page opens in its final place: colours and `banFit` run inside `tab()`, before the first paint. Never animate something from outside the screen sideways (`translateX` in vw): Android widens the page and everything shifts, and `banFit` then measures it wrong.
- Never restyle the whole document on a key press. Check the remote stays under about 60 ms per press.
- Must fit 1920×1080, 1280×720 and 960×540 without scrolling. **Most Android TVs are 960×540** (`@media … max-height:620px` at the end of the CSS). Check with 6 and 8 players (8 is the most), both languages. Only the players page and the topics of ذا فلور scroll.

## Remote and overlays

- **The pointer** is one element over everything (`#ptr`): a line in the colour of the open game with a cream edge, photo corners on big cards only. It glides with `transform` and follows the focused button (`place`, `track`). Do not give `:focus` an outline or a shadow, and no yellow: the owner found the old yellow frame ugly, and its sides were cut off by the rows.
- Every button must be reachable with the arrows, and no button may be a dead end. A held key never runs ahead of the picture (`mvg`).
- The main button of a screen gets one of the ids in the `best()` regex (`hzgo`, `abgo`, `trst`…). After a re-render, focus it again.
- A full-screen overlay with buttons needs the class `m13ov` so the remote stays inside it.
- **Never bind a button with `$('#id')` in a page that shares an engine with another page.** The three word games have the same ids (`wdgo`, `wdst`…): the click went to the hidden button of the game that was open before, and the visible one was dead. Look inside the page's own element, and empty the other pages (`wdRender`). Test every game also *after* its sisters were open, not only on a fresh page.
- The focus never lands by itself on a button that stops the game (`STP` in the remote code): an extra OK stopped it. A new stop button goes in that list, and its question is `askNo` (starts on «لا»), not `ask`. A held OK counts as one press.

## Tournament (البطولة)

- **Points are real, never scaled** (the owner's rule): 700 in the game is 700 in the table. «✏ تعديل» lets them correct a mistake by hand.
- Every game with teams lets you choose them, every game that has a judge asks who it is. Shared pieces: `tmChips`, `tmJdg`, `tmBind`, and `trTms` in the tournament.
- The awards at the end (`AWS`) give bonus points and may change the winner. They vary: different awards and different sentences every time. Big achievements get a full show (`acBig`).
- The winner's real photo is shown at the end.
- **The judge is one of the players.** They do not play, and they get exactly what the winning team gets (the owner's rule). It applies to every game with a judge: فريقان وحكم, وحش الـ600, ذا فلور and مافيا (`trJk`); `trJd(k)` says who it is, `trRes` gives the points.
- The TV asks «مين الحكم؟» before each of these games (`trJbar`) and forgets the answer after it (`trJ0`), so the same person does not judge every time. The judge does not count as a winner of the game, and a «رهان» card comes back to them.
- The judge's phone gets a button «أنا الحكم بهاللعبة», and after it «رجّعني <name>» (`jg` in `pushHost`).
- The winner of a game is decided on the points before the doubles and boosts.
- **After a game** (`trAnim`): the points of the game land first, without doubles. Then the ×2 of the last game or the boost, then one show for every wild card that was played, only those (`wcShow`: "had 120, but played double, so 240"; in a steal the points fly from one to the other). The steps come from `wcSteps`, each with the points before (`o`) and after (`p`). Then the totals count and the overtakes run. The cards stay written beside the table (`trWcs`).
- **The end:** last game → the table before the prizes → every prize on the live table (`aw`: the points land, the row climbs, the text stays until somebody presses) → `aft`, before and after side by side with ▲▼ → podium (`pod`) → champion. `trBn(n)` counts the first n prizes. Players with the same points at the top are champions together (`trTop`).
- **Surprises in the middle** («مفاجآت بالنص», `TRS.su`, on by default): between two games a mini-game may jump in (`suPlan` chooses the gaps at the start, never two in a row; `suGo` → page `TR.st='sur'` → `suPlay` → `suWon`). The prize goes from 100 (first in the table) to 300 (last), nobody loses, and with 4 players or more it is sometimes only for the bottom half. The games are in `SUG` (phone games only when everybody playing has a phone), the tasks of «أوّل واحد» in `FTC`. The points are kept in the log (`l.s`), apart from the points of the game.

## Phones

- **Identity lock:** while a game is running nobody can take another player's place (`idLock`, `lk`); a change has to be approved on the TV (`askTv`).
- **Remote on a phone** is optional: «🎮 بدّي الريموت», approved on the TV (`rc…`).
- Photos are sent again until the TV says it got them (outbox); a phone reconnects by itself, and the TV says goodbye on `pagehide` so it is quick.
- Never use `confirm`/`alert`: they freeze the TV. Use `ask`, `tell`, `noGo`.
- In `phoneView` declare variables before `setMe` runs: a phone that is already known draws at once.
- Games publish through `PG={tab,id,pub,on}`. `pub()` **must include `id`**, otherwise phone messages are dropped. Never use a field named `t`.
- Pictures go as data URLs under 200,000 characters and stay in memory only.

## Camera games (هزة, first group)

One engine, eight games. `HZ.g='hid'` and `HZ.cg` is `hide`, `shad`, `wall`, `mirr`, or one of the live ones `fruit`, `goal`, `laser`, `eat` (names and texts in `CGS`). To add a camera game, add an entry there plus what it shows and how it is judged; keep everything else.

- **Flow of every round (the owner asked for this):** live view → 3-2-1 → flash, the picture becomes a printed photo → verdict stamp → sudden square zoom on each player's face (`hidFace`) → next. After the last round, a pile of the funniest faces (`hidMont`), then the winner.
- **Orientation:** one player = phone upright, two players = phone sideways with the screen split in half. The TV layout follows (`.hdf.por`). If the phone's rotation lock is on, the phone reads gravity and sends `{c:'rot'}`; the picture is turned by us. There is also a manual button.
- **Poses:** `POSES` holds limb angles, `poseFK` builds the body, `poseDraw` draws it on the TV and on the phone (same function, so what you see is what is judged), `poseSim` compares it with the player. The size comes from the player's own height (`cal`). الحيط needs both: body inside the hole *and* the right pose, otherwise standing still would pass.
- The camera phone calls the TV over WebRTC; if no video arrives in about 6 s it sends small JPEG frames instead.
- Body detection runs on the phone with `lib/pose/` (MediaPipe, Apache-2.0). Our copy is modified: it never sends usage metrics. Redo that change if you update it (`flush` in `vision_bundle.mjs`).
- The width of the picture given to the detector must be a multiple of 4 or it crashes. We use multiples of 16.
- **Live games** (`lv:1` in `CGS`, state `play`): the phone runs MediaPipe in video mode (`camLive`, one tracker per half of the screen) and sends `{c:'lm'}` about 15–25 times a second; the TV runs the game (`LVG[cg]`: `init`, `tick`, `lm`). Units: 1 = picture height, x from 0 to `ar`. Everything that moves is an element moved with `transform` (`lvEl`, `lvAt`), never canvas or layout. `lvShot` takes the funny picture once, at an exciting moment.
- لقّط بتمّك uses the face model (`face_landmarker.task`, loaded only for that game). The other games use the pose model.
- Any new live game must be checked with a good player and with somebody standing still: standing still should score about zero.
- المراية is two shots in one turn (`HZ.mp` 0 = inventor, 1 = copier). Clear timers between them (`hdStop`), or the first shot's fallback ends the second.
- Face jokes stay light: captions about the moment, never about how somebody looks.

## Word games (فرفطها، إنسان حيوان شي، حرفين وكلمة)

One engine, three sections: `WD.g` is `kw`, `ih` or `hr` (tabs `kwTab`, `ihTab`, `hrTab`). The names are temporary, the owner may change them: they are in `WDN`, the tab buttons and `GMX`.

- States: `pick` (hr only, letters chosen in secret) → `open` (show) → `play` → `rev` (review) → `show`. The clock starts in `wdPlay`, after the show.
- The TV judges, never the phone. `wdN` makes similar letters equal, `wdK` looks a word up in `lib/words/ar.txt` (plain string search, no `Set`: fast enough and light on memory).
- A word that is not in the list is never refused at once: it waits, then the others vote on their phones (`vt`), and the remote has the last word. 
- Without phones: فرفطها gives every player their own word with letters on the screen (or a real keyboard), حرفين وكلمة asks who found it first.
- **إنسان حيوان شي has no judge and no 15 (the owner's rule).** Everybody writes on their phone (`any:1` in `WDS.ih`: one phone is enough, the others write on paper). When the time ends the phones lock and send what is written (`lock`, 0.9 s), then one table shows all the answers. Every written answer starts at 10, a press goes 10 → 5 → 0 → 10 (`ihTap`), nothing written = 0. The TV only *suggests*: `≈` on words that look alike in a column (`ihSim`, `ihGr`), and the first press on one lowers them together. The points are added with `#ihnx`. The phones show their own answers and points (`an`, `ip` in `wdPub`); the old `rs` branch in `phoneView` is for TVs with an older app.
- New big words go in `KWB`; pick ones that hide at least 60 common words.

## Every release

Bump the cache name in `sw.js`, and add new posters to its list.

## The loading screen

Red paper and a gold star, the four words fly in and slam, game objects pop at the sides, a funny line under a progress bar, then the paper opens like a curtain. It exists twice, keep both the same: `#ldr` in `index.html` (inline script right after `<body>`, closed by `ldX()` at the end of the main script) for browsers and phones, and `Loading.java` for the first start of the app (closed by `APP.ready()`, after the pictures on the screen are ready, `ldW`). The page stays empty (`.ldh`) until its code runs, so nothing heavy is drawn behind the scene. In the app it is a `SurfaceView` with its own drawing thread, because creating the WebView blocks the main thread: never draw it from the main thread again. It draws with `lockCanvas` (the processor), never `lockHardwareCanvas`: that one waits for the RenderThread, which the starting WebView blocks for more than a second. It logs `loading longest frame` and, for a slow one, what it waited for (`wait` = the TV's screen was busy with the first drawing of the game, not us). The curtain opens after the game is drawn twice (`drawn` in `LauncherActivity`) and the posters are decoded (`decoding='sync'` in `ldW`), otherwise it opens on empty posters. In the browser every piece moves with CSS only, and the pictures are preloaded in the head. The star does not turn. **Never hide the WebView itself** (alpha 0, invisible): a page that is not drawn goes to sleep and the start takes up to 15 seconds more. The TV test reports the opening times and has a recording (`load.mp4`). Pictures: `img/clg/ld/` (small on purpose, they load before everything). The funny lines are in three places: `index.html`, `Loading.java`, and the English ones in `tools/en/patch.js`. `APP.lang` tells the app which language to open with next time.

Its sound (slams, pops, a darbuka beat while it loads, a hit when the curtain opens) is made by code: `LDS` in the inline script. The app plays files made from the same code: after changing it run `node android/tools/ld-sound.js` and commit `res/raw/ld_*.ogg`. It is silent when the game's sound is off (`APP.sound` tells the app), on phones that join, and in a browser until the first touch or key (the browser's rule).

## The logo

The four words شو في ما في on torn paper pieces, red paper with a gold star above, cream paper below (master: `android/logo-1024.png`). It lives in `icon-*.png`, `apple-touch-icon.png`, `android/store_icon.png` and `android/app/src/main/res` (`ic_launcher`, `ic_maskable`, and `banner` for the TV home screen); its four words are also `img/clg/ld/t1..t4.webp`. When it changes, replace all of them and raise the `?v=` on the icon links in `manifest.json`, `index.html` and `sw.js`, otherwise installed copies keep the old picture. The Android picture only changes with a new APK.

## The three versions (the owner asked for exactly these)

1. The website. 2. `android/app` → `shu-fi-ma-fi.apk`, standalone, nothing to do with Chrome. 3. `android/chrome` → `shu-fi-ma-fi-chrome.apk`, opens the live site in full screen through Chrome (Trusted Web Activity), for TVs whose WebView is too old for the second. It has its own id (`app.vercel.shu_fi_ma_fi.chrome`), so both can be installed; the id and the signing key are in `.well-known/assetlinks.json`, without them Chrome shows its address bar. It has no `APP` bridge, needs internet, and is always on the newest site, so it needs no update. Every release publishes both APKs. Everything on GitHub (README, its cards from `tools/readme/cards.js`, release pages) is written in English: the owner asked for it.

## The Android app

Standalone: the game files are packed into the APK (`copyGame` in `android/app/build.gradle`) and shown in the app's own WebView (`LauncherActivity.java`). It never loads the website; the site address is only the origin and what the QR shows, so phones join from their browser.

- In the game, `APP` (`window.ShoofeeApp`, null in a browser) is the bridge: `ready exit say update version lang`. Java calls `appBack()` (Back button), `appNew(v)` and `appUp(text)` (update button).
- WebView has no `wakeLock`, `speechSynthesis`, install prompt or service worker: anything like that needs a native answer in the bridge.
- A change to the game reaches the TV only with a new APK. Every push to `main` that touches the game builds one, and the app shows «حدّث اللعبة». Phones always run the live site, so keep the messages between TV and phones compatible with the previous app version.
- The WebView is the TV's own (Android System WebView) and must be Chrome 88 or newer (`MIN_ENGINE`). On an older or missing one the app shows `OldEngine` (what is wrong, a button to update it in Google Play, the browser as second choice). It never jumps to a browser by itself: the owner took that for a broken app. `android/test/tv_old.py` checks it on an Android 9 TV.
- `lib/pose` is left out of the APK (phones only). Everything else the TV needs must be in `index.html`, `img/`, `lib/` or `pics.json`; nothing from other hosts.
- Branch pushes run `android/test/tv.py` on an Android TV emulator. Read its report and pictures in the `apk-test` pre-release.
