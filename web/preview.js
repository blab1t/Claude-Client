// The picture next to the wizard: a photo from the game, with the modules drawn on top the way the client does it.
// SCENE holds the camera of that photo and where everything was, relative to the player's feet.
{
const FONT = " ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789,._-()";
const FACES = {down: [0, 1, 2, 3], up: [4, 5, 6, 7], north: [0, 1, 5, 4], south: [3, 2, 6, 7], west: [0, 3, 7, 4], east: [1, 2, 6, 5]};
const ITEMS = {"item.ingotIron": ["Iron", "#E4E7EB"], "item.ingotGold": ["Gold", "#FFC145"], "item.diamond": ["Diamonds", "#3FD0E0"], "item.emerald": ["Emeralds", "#4CC38A"]};
const ARROWS = {
    Arrow: [0, -9, 7.5, 7.5, 0, 4, -7.5, 7.5], Triangle: [0, -8, 8, 6, -8, 6], Chevron: [0, -7, 9, 3.5, 6, 6.5, 0, 0, -6, 6.5, -9, 3.5],
    Dot: Array.from({length: 48}, (_, i) => i % 2 ? -5 * Math.cos((i - 1) * Math.PI / 24) : 5 * Math.sin(i * Math.PI / 24))
};
const ACCENT = "#FF7A45", WINDOW = "#0F1115", TEXT = "#F1F3F5", UI = '"Segoe UI",system-ui,sans-serif';
/** How many pixels of the photo one block takes up at a distance of one block. */
const FOCUS = SCENE.height / 2 / Math.tan(35 * Math.PI / 180);

const canvas = document.getElementById("scene"), c = canvas.getContext("2d"), tint = document.createElement("canvas").getContext("2d");
const images = {};
let last, W, H, zoom, left, top, unit;

for (const name of ["bright.webp", "dark.webp", "sprites.png"]) {
    const image = images[name] = new Image();
    image.onload = () => draw();
    image.src = "scene/" + name;
}

function rgba(hex, alpha) {
    const n = parseInt(hex.slice(1), 16);
    return `rgba(${n >> 16},${n >> 8 & 255},${n & 255},${alpha})`;
}

function mix(a, b, t) {
    const part = shift => { const x = parseInt(a.slice(1), 16) >> shift & 255, y = parseInt(b.slice(1), 16) >> shift & 255; return Math.round(x + (y - x) * t) << shift; };
    return "#" + (part(16) | part(8) | part(0)).toString(16).padStart(6, "0");
}

function clip([x, y, z]) {
    const m = SCENE.matrix;
    return [0, 1, 3].map(row => m[row] * x + m[4 + row] * y + m[8 + row] * z + m[12 + row]);
}

function toScreen([x, y, w]) {
    return [left + (x / w + 1) / 2 * SCENE.width * zoom, top + (1 - y / w) / 2 * SCENE.height * zoom, w];
}

function project(point) {
    return toScreen(clip(point));
}

function corners([x1, y1, z1, x2, y2, z2]) {
    return [[x1, y1, z1], [x2, y1, z1], [x2, y1, z2], [x1, y1, z2], [x1, y2, z1], [x2, y2, z1], [x2, y2, z2], [x1, y2, z2]].map(project);
}

function polygon(points) {
    c.beginPath();
    for (const [x, y] of points) c.lineTo(x, y);
    c.closePath();
}

function face(box, side, color, alpha) {
    const all = corners(box);
    c.fillStyle = rgba(color, alpha);
    polygon(FACES[side].map(i => all[i]));
    c.fill();
}

function outlined(box, color, alpha) {
    const all = corners(box);
    c.fillStyle = rgba(color, alpha);
    for (const side in FACES) { polygon(FACES[side].map(i => all[i])); c.fill(); }
    c.strokeStyle = color;
    c.lineWidth = W < 500 ? 1 : 1.6;
    for (const side of ["down", "up"]) { polygon(FACES[side].map(i => all[i])); c.stroke(); }
    c.beginPath();
    for (let i = 0; i < 4; i++) { c.moveTo(all[i][0], all[i][1]); c.lineTo(all[i + 4][0], all[i + 4][1]); }
    c.stroke();
}

function line(points, width, color) {
    c.strokeStyle = rgba(color, 0.82);
    c.lineWidth = width;
    c.beginPath();
    for (let i = 1; i < points.length; i++) {
        let a = clip(points[i - 1]), b = clip(points[i]);
        if (a[2] < 0.05 && b[2] < 0.05) continue;
        // A path can start right at the camera, so the part behind it has to go.
        const cut = (from, to) => { const t = (0.05 - from[2]) / (to[2] - from[2]); return from.map((v, k) => v + (to[k] - v) * t); };
        if (a[2] < 0.05) a = cut(a, b);
        if (b[2] < 0.05) b = cut(b, a);
        c.moveTo(...toScreen(a).slice(0, 2));
        c.lineTo(...toScreen(b).slice(0, 2));
    }
    c.stroke();
}

function gameTextWidth(text) {
    let width = 0;
    for (const letter of text) width += SCENE.widths[FONT.indexOf(letter)];
    return width;
}

/** Text in the game's own font. Size is how big one of its pixels gets. */
function gameText(text, x, y, size, color) {
    const width = gameTextWidth(text) * 3, sprites = images["sprites.png"];
    if (!width || !sprites.naturalWidth) return;
    const letters = document.createElement("canvas").getContext("2d");
    for (const layer of [letters, tint]) { layer.canvas.width = width; layer.canvas.height = 27; }
    let at = 0;
    for (const letter of text) {
        const i = FONT.indexOf(letter), wide = SCENE.widths[i] * 3;
        letters.drawImage(sprites, i % 35 * 30, 72 + Math.floor(i / 35) * 36, wide, 27, at, 0, wide, 27);
        at += wide;
    }
    // Colors the letters and their darker shadow, and cuts them out again.
    tint.drawImage(letters.canvas, 0, 0);
    tint.globalCompositeOperation = "multiply";
    tint.fillStyle = color;
    tint.fillRect(0, 0, width, 27);
    tint.globalCompositeOperation = "destination-in";
    tint.drawImage(letters.canvas, 0, 0);
    c.drawImage(tint.canvas, x, y, width / 3 * size, 9 * size);
}

function label(text, point, color) {
    const [x, y, depth] = project(point);
    const size = Math.max(0.02, Math.hypot(...point) * 0.003) * FOCUS * zoom / depth;
    gameText(text, x - gameTextWidth(text) * size / 2, y - 9 * size, size, color);
}

function font(size) {
    c.font = `${size}px ${UI}`;
    c.textBaseline = "middle";
}

function shadowText(text, x, y, color, alpha) {
    c.textAlign = "center";
    c.fillStyle = `rgba(0,0,0,${0.69 * alpha})`;
    c.fillText(text, x + unit, y + unit);
    c.fillStyle = rgba(color, alpha);
    c.fillText(text, x, y);
}

function pill(text, y, dot) {
    font(11 * unit);
    c.textAlign = "left";
    const width = c.measureText(text).width + 34 * unit, x = (W - width) / 2;
    c.fillStyle = rgba(WINDOW, 0.97);
    c.beginPath(); c.roundRect(x, y - 13 * unit, width, 26 * unit, 13 * unit); c.fill();
    c.fillStyle = dot;
    c.beginPath(); c.arc(x + 14.5 * unit, y, 3.5 * unit, 0, 7); c.fill();
    c.fillStyle = TEXT;
    c.fillText(text, x + 23 * unit, y);
}

const center = b => [(b[0] + b[3]) / 2, (b[2] + b[5]) / 2];
const seconds = path => (path.ticks / 20).toFixed(1);

/** The color of a flight path says what it ends at. */
function landing(get, path) {
    return get(path.hit ? "Player hit" : !path.side ? "No landing" : path.side === "up" ? "Top of block" : "Side of block");
}

function flight(path, color) {
    line(path.points, (W < 500 ? 1 : 1.6) * (path.hit ? 2 : 1), color);
    const [x, y, z] = path.points[path.points.length - 1];
    if (path.side) {
        const [a, b, d] = {up: [0.3, 0.02, 0.3], down: [0.3, 0.02, 0.3], east: [0.02, 0.3, 0.3], west: [0.02, 0.3, 0.3], north: [0.3, 0.3, 0.02], south: [0.3, 0.3, 0.02]}[path.side];
        outlined([x - a, y - b, z - d, x + a, y + b, z + d], color, 0.28);
    } else if (path.hit && path.hit !== "self") {
        outlined(path.hit, color, 0.31);
    }
}

const MODULE_VIEWS = {
    "BedESP": get => {
        if (get("Highlight obsidian")) for (const block of SCENE.obsidian) outlined(block, get("Obsidian color"), 0.22);
        for (const bed of SCENE.beds) {
            if (get("Highlight open sides")) for (const [side, half] of bed.open) face(half, side, get("Open side color"), 0.63);
            outlined(bed.box, get("Color"), 0.22);
            const [x, z] = center(bed.box);
            if (get("List defense blocks")) label(bed.text, [x, 1.4, z], get("Open side color"));
        }
    },
    "ItemESP": get => {
        const piles = [], reach = get("Count together (blocks)");
        for (const item of SCENE.items) {
            const [kind, color] = ITEMS[item.item];
            if (!get(kind)) continue;
            const pile = reach > 0 && piles.find(p => p.color === color && Math.hypot(...p.at.map((v, i) => v - item.at[i])) <= reach);
            if (!pile) { piles.push({color, at: item.at, box: item.box, count: item.count}); continue; }
            pile.box = pile.box.map((v, i) => i < 3 ? Math.min(v, item.box[i]) : Math.max(v, item.box[i]));
            pile.count += item.count;
        }
        for (const {box, color, count} of piles) {
            outlined(box, color, 0.31);
            const [x, z] = center(box);
            if (get("Show amount") && count > 1) label(String(count), [x, box[4] + 0.2, z], color);
        }
    },
    "ESP": (get, players) => {
        for (const p of players) {
            if (!get(p.invisible ? "Invisible players" : "Visible players")) continue;
            const color = p.invisible ? get("Invisible color") : get("Team colors") && p.team || get("Color"), [x, z] = center(p.box);
            if (project([x, 1, z])[2] < 0.5) continue;
            outlined(p.box, color, 0.19);
            if (get("Name tags")) label(`${p.name}  ${p.hp} HP  ${Math.round(p.blocks)}m`, [x, p.box[4] + 0.7, z], color);
            if (!get("Armor and held item")) continue;
            const [sx, sy] = project([x, p.box[4] + (get("Name tags") ? 1.1 : 0.7), z]), size = 36 * zoom;
            p.gear.forEach((icon, i) => c.drawImage(images["sprites.png"], icon * 54, 0, 48, 48, sx + (i - p.gear.length / 2) * size, sy - size, size, size));
        }
    },
    "Trajectories": get => {
        for (const path of SCENE.aims) if (path.own || get("Other players' aim")) flight(path, landing(get, path));
    },
    "ProjectileWarning": get => {
        for (const path of SCENE.flying) {
            const pearl = path.name === "Pearl", danger = path.hit === "self" && !pearl, marked = pearl && get("Mark pearl landings");
            const color = danger ? get("Danger color") : landing(get, path), [x, y, z] = path.points[path.points.length - 1];
            if (get("Show flight paths") || marked) flight(path, color);
            if (marked && path.side) label(`Pearl in ${seconds(path)}s`, [x, y + 0.5, z], color);
            if (danger && get("Show countdown")) pill(`${path.name} in ${seconds(path)}s`, H / 2 + 36 * unit, get("Danger color"));
        }
    },
    "EnemyArrows": (get, players) => {
        const half = Math.atan(W / 2 / (FOCUS * zoom)) * 180 / Math.PI;
        for (const p of players) {
            if (p.blocks > get("Range") || !get("Also in view") && Math.abs(p.angle) < half) continue;
            const far = p.blocks / get("Range"), alpha = get("Opacity %") / 100 * (get("Fade when far") ? 1 - 0.75 * far : 1), by = get("Color by");
            const color = by === "Team" ? p.team || get("Color") : by === "Fixed" ? get("Color") : far < 0.5 ? mix("#FF5C5C", "#FFC145", far * 2) : mix("#FFC145", "#4CC38A", far * 2 - 1);
            const angle = p.angle * Math.PI / 180, size = get("Arrow size %") / 100, reach = get("Circle radius") * unit;
            const x = W / 2 + Math.sin(angle) * reach, y = H / 2 - Math.cos(angle) * reach, shape = ARROWS[get("Shape")];
            c.save();
            c.translate(x, y); c.rotate(angle); c.scale(size * unit, size * unit);
            polygon(shape.reduce((all, v, i) => (i % 2 ? all[all.length - 1].push(v) : all.push([v]), all), []));
            c.fillStyle = rgba(color, alpha); c.fill();
            c.strokeStyle = get("Outline") ? `rgba(0,0,0,${0.69 * alpha})` : rgba(color, alpha);
            c.lineWidth = 1.2 / size; c.stroke();
            c.restore();
            const text = ((get("Show name") ? p.name + " " : "") + (get("Show distance") ? Math.round(p.blocks) + "m" : "")).trim();
            font(11 * unit);
            if (text) shadowText(text, x, y + (9 * size + 9) * unit, color, alpha);
        }
    },
    "BedAlarm": (get, players) => {
        const near = players.filter(p => p.fromBed <= get("Distance")).sort((a, b) => a.fromBed - b.fromBed)[0];
        if (near) pill(`${near.name}${near.invisible ? " (invisible)" : ""} is ${Math.round(near.fromBed)}m from your bed`, H / 4, get("Color"));
    }
};

function hud(get, names) {
    const s = unit * get("Size %") / 100, gray = get("Presets") === "Grayscale", right = get("Side") === "Right", edge = get("Margin") * s;
    font(13 * s);
    const row = Math.round(12 * s), rows = names.map(name => ({name, wide: (gray ? gameTextWidth(name) * s : c.measureText(name).width) + 9.5 * s})).sort((a, b) => b.wide - a.wide);
    if (get("Background")) {
        c.fillStyle = rgba(WINDOW, 0.85);
        rows.forEach(({wide}, i) => {
            const corner = Math.min(4 * s, i + 1 < rows.length ? wide - rows[i + 1].wide : 4 * s);
            c.beginPath();
            c.roundRect(right ? W - edge - wide : edge, edge + i * row, wide, row, right ? [0, 0, 0, corner] : [0, 0, corner, 0]);
            c.fill();
        });
    }
    rows.forEach(({name, wide}, i) => {
        const x = right ? W - edge - wide : edge, y = edge + i * row, color = gray ? mix("#F0F0F0", "#6E6E6E", (Math.sin(i * 0.55) + 1) / 2) : ACCENT;
        c.fillStyle = color;
        c.fillRect(right ? x + wide - 1.5 * s : x, y, 1.5 * s, row);
        const textX = x + (right ? 4 : 5.5) * s, middle = y + row / 2;
        if (gray) return gameText(name, textX, middle - 4.5 * s, s, color);
        if (!get("Background")) return shadowText(name, textX + (wide - 9.5 * s) / 2, middle, TEXT, 1);
        c.textAlign = "left";
        c.fillStyle = TEXT;
        c.fillText(name, textX, middle);
    });
}

function draw() {
    if (!last || !canvas.clientWidth) return;
    const {chosen, listed, opened} = last, dpr = Math.min(2, devicePixelRatio || 1);
    W = canvas.clientWidth; H = canvas.clientHeight;
    canvas.width = W * dpr; canvas.height = H * dpr;
    c.setTransform(dpr, 0, 0, dpr, 0, 0);
    c.lineJoin = "round";
    zoom = Math.max(W / (W < 500 ? 850 : 1100), H / SCENE.height);
    left = (W - SCENE.width * zoom) / 2;
    top = (H - SCENE.height * zoom) / 2;
    unit = Math.max(0.85, Math.min(1.5, W / 560));
    // A module whose settings are open is always visible. Otherwise changing them would do nothing.
    const isOn = name => chosen[name].enabled || opened.has(name);
    const reader = name => {
        const module = MODULES.find(m => m.name === name), mine = chosen[name].settings;
        return key => mine[key] !== undefined ? mine[key] : module.settings.find(s => s.name === key).value;
    };

    const photo = images[isOn("Fullbright") ? "bright.webp" : "dark.webp"];
    if (photo.naturalWidth) c.drawImage(photo, left, top, SCENE.width * zoom, SCENE.height * zoom);
    if (!images["sprites.png"].naturalWidth) return;
    const bar = Math.min(3 * zoom, W * 0.8 / 184);
    c.drawImage(images["sprites.png"], 0, 180, 552, 69, W / 2 - 92 * bar, H - 23 * bar, 184 * bar, 23 * bar);
    c.fillStyle = "rgba(255,255,255,.75)";
    c.fillRect(W / 2 - 1, H / 2 - 7, 2, 14);
    c.fillRect(W / 2 - 7, H / 2 - 1, 14, 2);

    const players = SCENE.players.filter(p => !(p.npc && chosen["AntiBot"].enabled && reader("AntiBot")("Hide NPCs")));
    for (const name in MODULE_VIEWS) if (isOn(name)) MODULE_VIEWS[name](reader(name), players);
    if (isOn("HUD")) hud(reader("HUD"), listed);
}

/** Modules that show up in the picture. All others only appear in the list. */
window.VISIBLE_MODULES = [...Object.keys(MODULE_VIEWS), "Fullbright", "HUD", "AntiBot"];
/** @param chosen as from suggest(), listed the names in the HUD, opened the modules whose settings are open */
window.showPreview = (chosen, listed, opened) => { last = {chosen, listed, opened}; draw(); };
const resized = new ResizeObserver(draw);
resized.observe(canvas);
}
