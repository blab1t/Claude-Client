{
const STEPS = ["Playing", "Strength", "Modules", "Import"];
const CATEGORIES = {COMBAT: "Combat", MOVEMENT: "Movement", PLAYER: "Player", RENDER: "Render", OTHER: "Other", MISC: "Other"};
const NAME = /^[A-Za-z0-9_-]{1,24}$/;
const $ = id => document.getElementById(id);

const start = {step: 0, reached: 0, play: "bedwars", click: "Single", level: "careful", name: "wizard", edits: {}};
let state = Object.assign({}, start, {edits: {}});
try {
    const kept = JSON.parse(localStorage.getItem("wizard"));
    // Answers from an older version of the page may not exist any more.
    if (kept && PLAYS.some(p => p.id === kept.play) && LEVELS.some(l => l.id === kept.level) && CLICKS.some(c => c.id === kept.click)
            && STEPS[kept.step] && typeof kept.edits === "object" && typeof kept.name === "string") state = Object.assign({}, start, kept);
} catch (e) { /* Nothing kept, or not allowed to. */ }
const open = new Set();

/** The suggestion with what the player changed by hand on top. */
function chosen() {
    const result = suggest(state);
    for (const module of MODULES) {
        const edit = state.edits[module.name], mine = result[module.name];
        if (!edit) continue;
        if (edit.enabled !== undefined) mine.enabled = edit.enabled;
        Object.assign(mine.settings, edit.settings);
    }
    return result;
}

function edit(module) {
    return state.edits[module] = state.edits[module] || {settings: {}};
}

function make(tag, props, ...children) {
    const element = Object.assign(document.createElement(tag), props);
    element.append(...children);
    return element;
}

function keep() {
    try { localStorage.setItem("wizard", JSON.stringify(state)); } catch (e) { /* Works without. */ }
    const now = chosen(), on = MODULES.filter(m => now[m.name].enabled && !BY_KEY.includes(m.name));
    const listed = now["HUD"].enabled ? on.filter(m => m.name !== "HUD" && now[m.name].settings["Show in HUD"] !== false) : [];
    showPreview(now, listed.map(m => m.name), state.step === 2 ? open : new Set());
}

function choices(title, key, options) {
    const set = make("fieldset", {className: "choices"}, make("legend", {textContent: title}));
    for (const option of options) {
        const input = make("input", {type: "radio", name: key, id: key + "-" + option.id, checked: state[key] === option.id});
        input.onchange = () => { state[key] = option.id; show(); $(input.id).focus(); };
        set.append(make("label", {className: "choice"}, input, make("b", {textContent: option.name}), make("span", {textContent: option.text})));
    }
    return set;
}

function control(module, setting, mine) {
    const id = (module.name + "-" + setting.name).replace(/\W+/g, "-");
    const value = mine.settings[setting.name] !== undefined ? mine.settings[setting.name] : setting.value;
    const row = make("div", {className: "setting"}, make("label", {htmlFor: id, textContent: setting.name}));
    const change = to => { edit(module.name).settings[setting.name] = to; keep(); };
    if (setting.type === "number") {
        const output = make("output", {textContent: value});
        const input = make("input", {type: "range", id, min: setting.min, max: setting.max, step: setting.step});
        input.value = value;
        row.classList.toggle("changed", value !== setting.value);
        input.oninput = () => { output.textContent = input.value; row.classList.toggle("changed", +input.value !== setting.value); change(+input.value); };
        row.append(output, input);
    } else if (setting.type === "mode") {
        const input = make("select", {id}, ...setting.modes.map(m => make("option", {value: m, textContent: m, selected: m === value})));
        input.onchange = () => { change(input.value); show(id); };
        row.append(input);
    } else if (setting.type === "boolean") {
        const input = make("input", {type: "checkbox", id, checked: value});
        input.onchange = () => { change(input.checked); show(id); };
        row.append(input);
    } else {
        const input = make("input", {type: "color", id, value});
        input.oninput = () => change(input.value.toUpperCase());
        row.append(input);
    }
    row.append(make("small", {textContent: setting.description}));
    return row;
}

function moduleCard(module, now) {
    const mine = now[module.name], id = "on-" + module.name.replace(/\W+/g, "-"), more = "more-" + id;
    const input = make("input", {type: "checkbox", id, checked: mine.enabled});
    input.onchange = () => { edit(module.name).enabled = input.checked; keep(); };
    const card = make("div", {className: "module"}), isOpen = open.has(module.name);
    const button = make("button", {id: more, textContent: isOpen ? "Close" : "Settings"});
    button.setAttribute("aria-expanded", isOpen);
    button.setAttribute("aria-label", module.name + " settings");
    button.onclick = () => { isOpen ? open.delete(module.name) : open.add(module.name); show(more); };
    card.append(make("div", {className: "top"},
        make("label", {}, input, make("span", {}, module.name, make("small", {textContent: module.description}))), button));
    if (!isOpen) return card;
    const values = {};
    for (const s of module.settings) values[s.name] = mine.settings[s.name] !== undefined ? mine.settings[s.name] : s.value;
    const shown = module.settings.filter(s => Object.entries(s.shownWhen || {}).every(([other, allowed]) => allowed.includes(values[other])));
    if (!VISIBLE_MODULES.includes(module.name)) card.append(make("div", {className: "settings"}, make("p", {className: "unseen", textContent: "This one changes how you play, so the picture only shows its name."})));
    card.append(make("div", {className: "settings"}, ...shown.map(s => control(module, s, mine))));
    return card;
}

const PAGES = [
    () => [choices("What do you play?", "play", PLAYS), ...(state.play === "bedwars" || state.play === "pvp" ? [choices("How do you click?", "click", CLICKS)] : [])],
    () => [make("p", {textContent: "This sets how much the modules help and how often they make mistakes. The values are a starting point and not tested against any anticheat."}),
        choices("Strength", "level", LEVELS)],
    () => {
        const now = chosen(), parts = [make("p", {textContent: "Switched on is what fits your answers. Change what you like. Orange numbers differ from the client's defaults."})];
        if (Object.keys(state.edits).length) {
            const undo = make("button", {id: "undo", textContent: "Undo my changes"});
            undo.onclick = () => { state.edits = {}; show(); };
            parts.push(undo);
        }
        for (const category of new Set(MODULES.map(m => m.category))) {
            const members = MODULES.filter(m => m.category === category && !BY_KEY.includes(m.name));
            if (members.length) parts.push(make("h3", {textContent: CATEGORIES[category] || category}), ...members.map(m => moduleCard(m, now)));
        }
        parts.push(make("p", {textContent: BY_KEY.join(" and ") + " are used with a key, so you set them up in the client."}));
        return parts;
    },
    () => {
        const name = make("input", {type: "text", id: "name", value: state.name, maxLength: 24, autocomplete: "off", spellcheck: false});
        const error = make("p", {id: "error", role: "alert"}), code = make("textarea", {id: "code", readOnly: true});
        code.setAttribute("aria-label", "Your config as text");
        const copy = make("button", {id: "copy", className: "main", textContent: "Copy config"});
        const write = async () => {
            const good = NAME.test(state.name);
            error.textContent = good ? "" : "Use 1 to 24 letters, numbers, - or _.";
            copy.disabled = !good;
            const wanted = state.name, text = good ? await shareCode(toConfig(wanted, chosen())) : "";
            if (wanted === state.name) code.value = text;
        };
        name.oninput = () => { state.name = name.value; copy.textContent = "Copy config"; keep(); write(); };
        copy.onclick = async () => {
            try { await navigator.clipboard.writeText(code.value); copy.textContent = "Copied"; }
            catch (e) { code.focus(); code.select(); copy.textContent = document.execCommand("copy") ? "Copied" : "Press Ctrl+C"; }
        };
        write();
        return [make("label", {htmlFor: "name", textContent: "Name of the config"}), name, error, code, make("div", {className: "row"}, copy),
            make("ol", {}, make("li", {textContent: "Click Copy config."}), make("li", {textContent: "Open the menu in the game and click Import config in the Configs panel."}),
                make("li", {textContent: "Click the new config to load it."})),
            make("p", {textContent: "Your other configs stay as they are. Keys are not part of this, so set them in the client. The client only works in singleplayer, on anticheat-test.com and on test.ccbluex.net."})];
    }
];
const TITLES = ["About you", "How strong should it be?", "Check the modules", "Take it into the game"];

/** Draws the current step. With an id it stays where it is and puts the focus back there. */
function show(focus) {
    const page = $("page"), top = page.scrollTop;
    page.replaceChildren(make("h2", {textContent: TITLES[state.step], tabIndex: -1}), ...PAGES[state.step]());
    page.scrollTop = top;
    if (focus && $(focus)) $(focus).focus({preventScroll: true});
    $("steps").replaceChildren(...STEPS.map((name, i) => {
        const button = make("button", {textContent: name, disabled: i > state.reached});
        if (i === state.step) button.setAttribute("aria-current", "step");
        button.onclick = () => go(i);
        return make("li", {}, button);
    }));
    $("back").style.visibility = state.step ? "" : "hidden";
    const last = state.step === STEPS.length - 1;
    $("next").textContent = last ? "Start over" : "Next";
    $("next").className = last ? "" : "main";
    keep();
}

function go(step) {
    state.step = step;
    state.reached = Math.max(state.reached, step);
    show();
    $("page").scrollTop = 0;
    $("page").querySelector("h2").focus();
}

$("back").onclick = () => go(state.step - 1);
$("next").onclick = () => {
    if (state.step < STEPS.length - 1) return go(state.step + 1);
    state = Object.assign({}, start, {edits: {}});
    open.clear();
    go(0);
};
show();
}
