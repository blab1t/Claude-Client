// What the config wizard picks for each answer. Values that are not listed here stay at the client's defaults.
// None of this is measured against an anticheat. Put better numbers in here once somebody has tested them.
var PLAYS = [
    {id: "bedwars", name: "Bedwars", text: "Beds, bridges and fights"},
    {id: "pvp", name: "Sword fights", text: "Duels and other close combat"},
    {id: "bridging", name: "Bridging", text: "Placing blocks and getting across"},
    {id: "seeing", name: "Only see more", text: "Shows things, never plays for you"}
];
var LEVELS = [
    {id: "careful", name: "Careful", text: "Helps a little and misses a lot, like a normal player"},
    {id: "balanced", name: "Balanced", text: "The client's own defaults"},
    {id: "strong", name: "Strong", text: "Helps a lot and is the easiest to notice"}
];
var CLICKS = [
    {id: "none", name: "I click myself", text: "No AutoClicker"},
    {id: "Single", name: "Normal", text: "One finger, about 8 a second", cps: 8},
    {id: "Jitter", name: "Jitter", text: "A shaking arm, about 11 a second", cps: 11},
    {id: "Butterfly", name: "Butterfly", text: "Two fingers, about 14 a second", cps: 14}
];

// Modules that only make sense for a moment, with a key that is chosen in the client.
var BY_KEY = ["Blink", "Freelook"];

// For which way of playing a module is switched on, and from which level: 0 careful, 1 balanced, 2 strong.
var PICKS = {
    "HUD": {bedwars: 0, pvp: 0, bridging: 0, seeing: 0},
    "AntiBot": {bedwars: 0, pvp: 0, bridging: 0, seeing: 0},
    "Fullbright": {bedwars: 0, pvp: 0, bridging: 0, seeing: 0},
    "NoHurtCam": {bedwars: 0, pvp: 0, seeing: 0},
    "Sprint": {bedwars: 0, pvp: 0, bridging: 0},
    "ESP": {bedwars: 0, pvp: 0, seeing: 0},
    "EnemyArrows": {bedwars: 0, pvp: 0, seeing: 0},
    "BedESP": {bedwars: 0, seeing: 0},
    "BedAlarm": {bedwars: 0, seeing: 0},
    "ItemESP": {bedwars: 0, seeing: 0},
    "Trajectories": {bedwars: 0, bridging: 0, seeing: 0},
    "ProjectileWarning": {bedwars: 0, bridging: 0, seeing: 0},
    "AimAssist": {bedwars: 0, pvp: 0},
    "Velocity": {bedwars: 1, pvp: 0},
    "Sprint Reset": {bedwars: 1, pvp: 0},
    "HitSelect": {pvp: 2},
    "No Hit Delay": {bedwars: 2, pvp: 1},
    "KB Displace": {bedwars: 2, pvp: 2},
    "KB Delay": {pvp: 2},
    "BridgeAssist": {bedwars: 0, bridging: 0},
    "FastPlace": {bedwars: 1, bridging: 1},
    "FastMine": {bedwars: 2},
    "GhostHand": {bedwars: 2},
    "NoJumpDelay": {bedwars: 1, bridging: 1},
    "Stair Jump": {bedwars: 2, bridging: 2}
};

var VALUES = {
    careful: {
        "AimAssist": {"Range": 4, "Field of view": 50, "Speed": 3.5, "Strength %": 35, "Reaction (ms)": 180, "Only moving mouse": true},
        "Velocity": {"Mode": "Jump reset", "Jump chance %": 40, "Perfect jumps %": 60},
        "Sprint Reset": {"Chance %": 75, "Max delay (ms)": 120, "Slow tap %": 15},
        "BridgeAssist": {"Min sneak release (ms)": 60, "Max sneak release (ms)": 230, "Sneak too long %": 10}
    },
    balanced: {},
    strong: {
        "AimAssist": {"Field of view": 120, "Speed": 9, "Strength %": 80, "Reaction (ms)": 70, "Overaim %": 10, "Help on target": true},
        "Velocity": {"Mode": "Both", "Jump chance %": 90, "Perfect jumps %": 95, "Reduce chance %": 100, "Reduce hits": 2},
        "Sprint Reset": {"Chance %": 100, "Max delay (ms)": 40, "Slow tap %": 3},
        "BridgeAssist": {"Min sneak release (ms)": 20, "Max sneak release (ms)": 90, "Sneak too long %": 2},
        "FastPlace": {"Average CPS": 16},
        "FastMine": {"Speed": 1.1, "Break delay": 150}
    }
};

/** Everything the answers lead to: {module: {enabled, settings}}, with the settings that differ from the defaults. */
function suggest(answers) {
    var level = LEVELS.findIndex(l => l.id === answers.level), result = {};
    for (var module of MODULES) {
        var from = (PICKS[module.name] || {})[answers.play];
        result[module.name] = {enabled: from !== undefined && level >= from, settings: Object.assign({}, VALUES[answers.level][module.name])};
    }
    var click = CLICKS.find(c => c.id === answers.click), clicker = result["AutoClicker"];
    clicker.enabled = click.id !== "none" && (answers.play === "bedwars" || answers.play === "pvp");
    if (clicker.enabled) Object.assign(clicker.settings, {"Technique": click.id, "Average CPS": click.cps});
    return result;
}

/** What the client's "Import config" reads. Like an export, it leaves out what is at its default. */
function toConfig(name, chosen) {
    var modules = {};
    for (var module of MODULES) {
        if (BY_KEY.includes(module.name)) continue;
        var mine = chosen[module.name], json = {}, settings = {};
        if (mine.enabled) json.enabled = true;
        for (var setting of module.settings) {
            var value = mine.settings[setting.name];
            if (value !== undefined && value !== setting.value) settings[setting.name] = value;
        }
        if (Object.keys(settings).length) json.settings = settings;
        if (Object.keys(json).length) modules[module.name] = json;
    }
    return {name: name, modules: modules};
}

/** The same text as "Export" in the client. Old browsers cannot pack, so they get the config itself, which imports just as well. */
async function shareCode(config) {
    var json = JSON.stringify(config);
    if (typeof CompressionStream === "undefined") return json;
    var packed = await new Response(new Blob([json]).stream().pipeThrough(new CompressionStream("deflate"))).arrayBuffer();
    var text = "";
    for (var byte of new Uint8Array(packed)) text += String.fromCharCode(byte);
    return "ClaudeClient:" + btoa(text).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}
