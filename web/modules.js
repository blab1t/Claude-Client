// Written by WizardModulesTest on every build. Do not edit.
var MODULES = [
  {
    "name": "AimAssist",
    "category": "COMBAT",
    "description": "Helps your crosshair onto enemies like a hand would.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Target",
        "description": "Whom it goes for: closest to your crosshair, closest to you, least health or least armor. Smart kills whoever it can kill soonest, and fights the one in the way until it gets there.",
        "value": "Angle",
        "type": "mode",
        "modes": [
          "Angle",
          "Distance",
          "Health",
          "Armor",
          "Smart"
        ]
      },
      {
        "name": "Stay on target",
        "description": "Keeps after the enemy you fight when you run past them, even behind you. Let go of attack to let go of them.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Range",
        "description": "How far away an enemy can be, in blocks.",
        "value": 4.5,
        "type": "number",
        "min": 3.0,
        "max": 8.0,
        "step": 0.1
      },
      {
        "name": "Field of view",
        "description": "Only starts on enemies inside this angle around your crosshair. 360 is all around you.",
        "value": 70.0,
        "type": "number",
        "min": 10.0,
        "max": 360.0,
        "step": 5.0
      },
      {
        "name": "Speed",
        "description": "How quick each movement is. Above 10 is faster than most people, so it is easier to notice.",
        "value": 5.0,
        "type": "number",
        "min": 1.0,
        "max": 15.0,
        "step": 0.5
      },
      {
        "name": "Strength %",
        "description": "How much of the way each movement covers. The rest is up to you. Silent always goes all the way.",
        "value": 50.0,
        "type": "number",
        "min": 10.0,
        "max": 100.0,
        "step": 5.0
      },
      {
        "name": "Up and down %",
        "description": "How much it helps up and down, compared to sideways. Silent always helps fully.",
        "value": 40.0,
        "type": "number",
        "min": 0.0,
        "max": 100.0,
        "step": 5.0
      },
      {
        "name": "Reaction (ms)",
        "description": "How long it takes to notice a new enemy or a mistake.",
        "value": 130.0,
        "type": "number",
        "min": 0.0,
        "max": 500.0,
        "step": 10.0
      },
      {
        "name": "Overaim %",
        "description": "How often a movement goes too far and has to be corrected.",
        "value": 20.0,
        "type": "number",
        "min": 0.0,
        "max": 100.0,
        "step": 5.0
      },
      {
        "name": "Overaim by %",
        "description": "How much too far it goes then, on average.",
        "value": 15.0,
        "type": "number",
        "min": 5.0,
        "max": 60.0,
        "step": 5.0
      },
      {
        "name": "Flick overaim %",
        "description": "How often a big, quick turn goes too far. Counts instead of Overaim % for those.",
        "value": 45.0,
        "type": "number",
        "min": 0.0,
        "max": 100.0,
        "step": 5.0
      },
      {
        "name": "Flick overaim by %",
        "description": "How much too far flicks go then, on average. It also misses up or down a bit more. Stops growing at turns of 60 degrees.",
        "value": 25.0,
        "type": "number",
        "min": 5.0,
        "max": 80.0,
        "step": 5.0
      },
      {
        "name": "Flick from (degrees)",
        "description": "From about how far a turn counts as a flick. Varies every time.",
        "value": 30.0,
        "type": "number",
        "min": 10.0,
        "max": 120.0,
        "step": 5.0
      },
      {
        "name": "Shake %",
        "description": "How much the hand trembles. 100 is natural.",
        "value": 50.0,
        "type": "number",
        "min": 0.0,
        "max": 200.0,
        "step": 10.0
      },
      {
        "name": "Curve %",
        "description": "How far movements stray from a straight line, also up and down. Different every time. 100 is natural.",
        "value": 100.0,
        "type": "number",
        "min": 0.0,
        "max": 300.0,
        "step": 10.0
      },
      {
        "name": "Slow start %",
        "description": "How gently movements speed up. Higher starts slower and is fastest later. Varies every time.",
        "value": 50.0,
        "type": "number",
        "min": 0.0,
        "max": 100.0,
        "step": 5.0
      },
      {
        "name": "Moving aim point",
        "description": "Drifts around on the body instead of always aiming at the same spot.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Help on target",
        "description": "Keeps helping while your crosshair is already on the enemy. Silent always does.",
        "value": false,
        "type": "boolean"
      },
      {
        "name": "Only attacking",
        "description": "Only helps while you hold or click attack.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Only moving mouse",
        "description": "Only helps while you move the mouse yourself.",
        "value": false,
        "type": "boolean"
      },
      {
        "name": "Not while mining",
        "description": "Lets go once you break a block for half a second.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Weapons only",
        "description": "Only helps while you hold a sword, an axe or a stick.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Also mobs",
        "description": "Helps with zombies and other mobs too, not only with players.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Silent",
        "description": "Only the server sees the aim move, and your hits go there. Meanwhile your own mouse only moves your screen.",
        "value": false,
        "type": "boolean"
      }
    ]
  },
  {
    "name": "AntiBot",
    "category": "OTHER",
    "description": "Filters NPCs and newly spawned players from player modules.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Hide NPCs",
        "description": "Ignores players missing from the tab list, such as shopkeepers.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Spawn grace (seconds)",
        "description": "Ignores players this long after they appear, which is when anticheats spawn fake ones.",
        "value": 0.0,
        "type": "number",
        "min": 0.0,
        "max": 10.0,
        "step": 0.5
      }
    ]
  },
  {
    "name": "AutoClicker",
    "category": "COMBAT",
    "description": "Hold attack to click like a real hand would.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Technique",
        "description": "Single is one finger, Jitter a shaking arm, Butterfly two fingers in turn, Drag short fast bursts.",
        "value": "Single",
        "type": "mode",
        "modes": [
          "Single",
          "Jitter",
          "Butterfly",
          "Drag"
        ]
      },
      {
        "name": "Average CPS",
        "description": "Clicks per second while rested. The real speed keeps moving around this.",
        "value": 9.0,
        "type": "number",
        "min": 4.0,
        "max": 20.0,
        "step": 0.5
      },
      {
        "name": "Randomness %",
        "description": "How uneven the clicks are. 0 is a machine, 100 is natural, more is sloppy.",
        "value": 100.0,
        "type": "number",
        "min": 0.0,
        "max": 200.0,
        "step": 5.0
      },
      {
        "name": "Changing habits",
        "description": "Picks a slightly different pace and finger rhythm about twice a minute.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Exhaustion",
        "description": "Gets slower and less even the longer you click, and recovers while you pause.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Stamina (seconds)",
        "description": "How long it takes until the hand is mostly tired.",
        "value": 25.0,
        "type": "number",
        "min": 5.0,
        "max": 120.0,
        "step": 5.0
      },
      {
        "name": "Jitter shakes aim",
        "description": "With the Jitter technique, every click moves the aim a little.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Silent shake",
        "description": "Only the server sees the aim shake. Your own screen stays still.",
        "value": false,
        "type": "boolean"
      },
      {
        "name": "Slower without enemy",
        "description": "Clicks slower while no enemy is within 6 blocks.",
        "value": false,
        "type": "boolean"
      },
      {
        "name": "Slower by %",
        "description": "How much slower it clicks without an enemy.",
        "value": 25.0,
        "type": "number",
        "min": 5.0,
        "max": 60.0,
        "step": 5.0
      },
      {
        "name": "Miss on flicks",
        "description": "Sometimes leaves out a click while you turn fast.",
        "value": false,
        "type": "boolean"
      },
      {
        "name": "Miss chance %",
        "description": "How many clicks are left out during a fast turn.",
        "value": 35.0,
        "type": "number",
        "min": 5.0,
        "max": 100.0,
        "step": 5.0
      },
      {
        "name": "Weapons only",
        "description": "Only clicks while you hold a sword, an axe or a stick.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Mine blocks normally",
        "description": "Keeps the button down on blocks, so you can still break them. In the middle of a fight only on beds.",
        "value": true,
        "type": "boolean"
      }
    ]
  },
  {
    "name": "BedAlarm",
    "category": "RENDER",
    "description": "Warns when an enemy gets close to your bed.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Distance",
        "description": "How close an enemy has to get to your bed, in blocks.",
        "value": 15.0,
        "type": "number",
        "min": 3.0,
        "max": 40.0,
        "step": 1.0
      },
      {
        "name": "Sound",
        "description": "Plays a sound every second while someone is there.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Volume %",
        "description": "How loud the sound is.",
        "value": 100.0,
        "type": "number",
        "min": 10.0,
        "max": 100.0,
        "step": 5.0
      },
      {
        "name": "Color",
        "description": "Color of the dot in the warning.",
        "value": "#FF5C5C",
        "type": "color"
      }
    ]
  },
  {
    "name": "BedESP",
    "category": "RENDER",
    "description": "Boxes beds, their open sides and what protects them.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Range (chunks)",
        "description": "How far around you beds are searched. A chunk is 16 blocks.",
        "value": 5.0,
        "type": "number",
        "min": 1.0,
        "max": 10.0,
        "step": 1.0
      },
      {
        "name": "Color",
        "description": "Color of the box around a bed.",
        "value": "#FF5C5C",
        "type": "color"
      },
      {
        "name": "Highlight open sides",
        "description": "Marks sides with only air, water, fire and the like in front of them.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Open side color",
        "description": "Color of the open sides and of the defense text.",
        "value": "#FFC145",
        "type": "color"
      },
      {
        "name": "List defense blocks",
        "description": "Names the blocks around the bed, the innermost layer first.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Highlight obsidian",
        "description": "Marks every block of obsidian that protects the bed, also behind other blocks.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Obsidian color",
        "description": "Color of the obsidian.",
        "value": "#A66BFF",
        "type": "color"
      }
    ]
  },
  {
    "name": "Blink",
    "category": "OTHER",
    "description": "Temporarily holds inbound and/or outbound network packets.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Direction",
        "description": "Choose which packet direction Blink holds.",
        "value": "Inbound",
        "type": "mode",
        "modes": [
          "Inbound",
          "Outbound",
          "Both"
        ]
      },
      {
        "name": "Max duration (seconds)",
        "description": "Automatically disables Blink after this many seconds.",
        "value": 5.0,
        "type": "number",
        "min": 1.0,
        "max": 30.0,
        "step": 1.0
      },
      {
        "name": "Show initial position",
        "description": "Marks your position when Blink is enabled.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Real Time Render",
        "description": "Keeps remote player movement, equipment, and block updates visible while inbound packets are held.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Disable on attack",
        "description": "Releases held packets when you attack an entity.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Disable on block interact",
        "description": "Releases held packets when you right-click a block.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Disable on block dig",
        "description": "Releases held packets when you start mining a block.",
        "value": true,
        "type": "boolean"
      }
    ]
  },
  {
    "name": "BridgeAssist",
    "category": "PLAYER",
    "description": "Sneaks at block edges while you bridge.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Edge variation",
        "description": "How early it may sneak, in blocks before the edge. Different for every block.",
        "value": 0.12,
        "type": "number",
        "min": 0.02,
        "max": 0.25,
        "step": 0.01
      },
      {
        "name": "Min sneak release (ms)",
        "description": "The shortest it keeps sneaking once a block is under you.",
        "value": 40.0,
        "type": "number",
        "min": 0.0,
        "max": 400.0,
        "step": 5.0
      },
      {
        "name": "Max sneak release (ms)",
        "description": "The longest it normally keeps sneaking once a block is under you.",
        "value": 190.0,
        "type": "number",
        "min": 0.0,
        "max": 400.0,
        "step": 5.0
      },
      {
        "name": "Sneak too long %",
        "description": "How often it lets go too late, like people do. The next two settings say how much.",
        "value": 5.0,
        "type": "number",
        "min": 0.0,
        "max": 40.0,
        "step": 1.0
      },
      {
        "name": "Min too long (ms)",
        "description": "The least it adds when it sneaks too long.",
        "value": 30.0,
        "type": "number",
        "min": 0.0,
        "max": 400.0,
        "step": 5.0
      },
      {
        "name": "Max too long (ms)",
        "description": "The most it adds when it sneaks too long.",
        "value": 100.0,
        "type": "number",
        "min": 0.0,
        "max": 400.0,
        "step": 5.0
      },
      {
        "name": "Min look down angle",
        "description": "Only works while you look down at least this far. 90 is straight down.",
        "value": 60.0,
        "type": "number",
        "min": 0.0,
        "max": 90.0,
        "step": 1.0
      },
      {
        "name": "Only walking backwards",
        "description": "Only works while you hold the back key.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Only holding blocks",
        "description": "Only works with blocks in your hand.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Avoid double sneaking",
        "description": "Diagonally, waits for the corner of the block and sneaks once there instead of once per edge.",
        "value": false,
        "type": "boolean"
      },
      {
        "name": "Sneak on jump",
        "description": "Also sneaks in the air when you jump near an edge, so you do not walk off after landing.",
        "value": false,
        "type": "boolean"
      },
      {
        "name": "Min jump sneak (ms)",
        "description": "The shortest it sneaks during a jump. It lets go in the air when the time is up.",
        "value": 500.0,
        "type": "number",
        "min": 50.0,
        "max": 800.0,
        "step": 10.0,
        "shownWhen": {
          "Sneak on jump": [
            true
          ]
        }
      },
      {
        "name": "Max jump sneak (ms)",
        "description": "The longest it sneaks during a jump. A normal jump takes 600 ms, and after landing the usual times count.",
        "value": 700.0,
        "type": "number",
        "min": 50.0,
        "max": 800.0,
        "step": 10.0,
        "shownWhen": {
          "Sneak on jump": [
            true
          ]
        }
      },
      {
        "name": "Next blocks",
        "description": "On depletion switches to the next slot with blocks when the ones in your hand are used up.",
        "value": "On depletion",
        "type": "mode",
        "modes": [
          "Never",
          "On depletion"
        ]
      },
      {
        "name": "Min switch delay (ms)",
        "description": "The shortest wait before it switches to the next blocks.",
        "value": 50.0,
        "type": "number",
        "min": 0.0,
        "max": 500.0,
        "step": 10.0,
        "shownWhen": {
          "Next blocks": [
            "On depletion"
          ]
        }
      },
      {
        "name": "Max switch delay (ms)",
        "description": "The longest wait before it switches to the next blocks.",
        "value": 150.0,
        "type": "number",
        "min": 0.0,
        "max": 500.0,
        "step": 10.0,
        "shownWhen": {
          "Next blocks": [
            "On depletion"
          ]
        }
      }
    ]
  },
  {
    "name": "EnemyArrows",
    "category": "RENDER",
    "description": "Points to enemies outside your view.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Shape",
        "description": "What points to an enemy.",
        "value": "Arrow",
        "type": "mode",
        "modes": [
          "Arrow",
          "Triangle",
          "Chevron",
          "Dot"
        ]
      },
      {
        "name": "Arrow size %",
        "description": "How big each arrow is.",
        "value": 100.0,
        "type": "number",
        "min": 50.0,
        "max": 300.0,
        "step": 10.0
      },
      {
        "name": "Circle radius",
        "description": "How far from your crosshair the arrows are.",
        "value": 70.0,
        "type": "number",
        "min": 20.0,
        "max": 250.0,
        "step": 5.0
      },
      {
        "name": "Opacity %",
        "description": "Lower is more see-through.",
        "value": 90.0,
        "type": "number",
        "min": 10.0,
        "max": 100.0,
        "step": 5.0
      },
      {
        "name": "Outline",
        "description": "A dark edge, so the arrows stand out on bright ground.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Color by",
        "description": "Team color, red when close to green when far, or always the color below.",
        "value": "Team",
        "type": "mode",
        "modes": [
          "Team",
          "Distance",
          "Fixed"
        ]
      },
      {
        "name": "Color",
        "description": "For Fixed, and for players without a team color.",
        "value": "#FF7A45",
        "type": "color"
      },
      {
        "name": "Fade when far",
        "description": "Makes the arrows of far away enemies more see-through.",
        "value": false,
        "type": "boolean"
      },
      {
        "name": "Show distance",
        "description": "Writes how many blocks away the enemy is.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Show name",
        "description": "Writes who it is.",
        "value": false,
        "type": "boolean"
      },
      {
        "name": "Also in view",
        "description": "Also points to enemies you can already see.",
        "value": false,
        "type": "boolean"
      },
      {
        "name": "Range",
        "description": "Ignores enemies further away than this many blocks.",
        "value": 40.0,
        "type": "number",
        "min": 5.0,
        "max": 100.0,
        "step": 5.0
      }
    ]
  },
  {
    "name": "ESP",
    "category": "RENDER",
    "description": "Shows players through walls, invisible ones too.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Visible players",
        "description": "Shows players who are not invisible.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Invisible players",
        "description": "Shows players with an invisibility potion.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Name tags",
        "description": "Name, health and distance above each player.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Armor and held item",
        "description": "Icons of what each player wears and holds.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Team colors",
        "description": "Uses the color of the team instead of the one below.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Color",
        "description": "For players without a team color.",
        "value": "#4D8DFF",
        "type": "color"
      },
      {
        "name": "Invisible color",
        "description": "For invisible players, whatever their team is.",
        "value": "#FF6BC1",
        "type": "color"
      }
    ]
  },
  {
    "name": "FastMine",
    "category": "PLAYER",
    "description": "Mines blocks faster.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Speed",
        "description": "How much faster blocks break. 1.00x is normal.",
        "value": 1.0,
        "type": "number",
        "min": 1.0,
        "max": 2.0,
        "step": 0.02
      },
      {
        "name": "Break delay",
        "description": "Pause after breaking a block. 250ms is normal, 0ms is instant.",
        "value": 250.0,
        "type": "number",
        "min": 0.0,
        "max": 250.0,
        "step": 50.0
      }
    ]
  },
  {
    "name": "FastPlace",
    "category": "PLAYER",
    "description": "Hold use to place blocks like a fast clicker would.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Technique",
        "description": "Single is one finger, Jitter a shaking arm, Butterfly two fingers in turn, Drag short fast bursts.",
        "value": "Single",
        "type": "mode",
        "modes": [
          "Single",
          "Jitter",
          "Butterfly",
          "Drag"
        ]
      },
      {
        "name": "Average CPS",
        "description": "Clicks per second while rested. The real speed keeps moving around this.",
        "value": 11.0,
        "type": "number",
        "min": 4.0,
        "max": 30.0,
        "step": 0.5
      },
      {
        "name": "Randomness %",
        "description": "How uneven the clicks are. 0 is a machine, 100 is natural, more is sloppy.",
        "value": 100.0,
        "type": "number",
        "min": 0.0,
        "max": 200.0,
        "step": 5.0
      },
      {
        "name": "Changing habits",
        "description": "Picks a slightly different pace and finger rhythm about twice a minute.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Exhaustion",
        "description": "Gets slower and less even the longer you click, and recovers while you pause.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Stamina (seconds)",
        "description": "How long it takes until the hand is mostly tired.",
        "value": 25.0,
        "type": "number",
        "min": 5.0,
        "max": 120.0,
        "step": 5.0
      },
      {
        "name": "Jitter shakes aim",
        "description": "With the Jitter technique, every click moves the aim a little.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Silent shake",
        "description": "Only the server sees the aim shake. Your own screen stays still.",
        "value": false,
        "type": "boolean"
      },
      {
        "name": "Throw faster too",
        "description": "Also clicks for snowballs, eggs and bottles o' enchanting.",
        "value": false,
        "type": "boolean"
      }
    ]
  },
  {
    "name": "Freelook",
    "category": "RENDER",
    "description": "Look around yourself without turning. On while you hold its key, which is left Alt at first.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Mode",
        "description": "Hold looks around while the key is down. Toggle starts with one press and stops with the next.",
        "value": "Hold",
        "type": "mode",
        "modes": [
          "Hold",
          "Toggle"
        ]
      },
      {
        "name": "Invert left/right",
        "description": "Moving the mouse to the right turns the camera to the left, and the other way round.",
        "value": false,
        "type": "boolean"
      },
      {
        "name": "Invert up/down",
        "description": "Moving the mouse up turns the camera down, and the other way round. Comes on top of Minecraft's own Invert Mouse.",
        "value": false,
        "type": "boolean"
      }
    ]
  },
  {
    "name": "Fullbright",
    "category": "RENDER",
    "description": "Lights up caves and nights.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      }
    ]
  },
  {
    "name": "GhostHand",
    "category": "PLAYER",
    "description": "Mine and place blocks through your teammates.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Mine blocks",
        "description": "Mines blocks behind a teammate, and opens chests. Not while you hold a sword.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Place blocks",
        "description": "Places the blocks in your hand behind a teammate.",
        "value": false,
        "type": "boolean"
      },
      {
        "name": "Also enemies",
        "description": "Reaches through enemies too, for example to get a bed they stand in front of. Never while you hold a weapon.",
        "value": false,
        "type": "boolean"
      }
    ]
  },
  {
    "name": "HitSelect",
    "category": "COMBAT",
    "description": "Skips clicks that would hit at a bad moment.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Mode",
        "description": "Hit second lets the enemy start the exchange, so that you hit back. Useful hits only skips clicks while they still flash red and take no damage, which the others do too. Criticals also skips clicks while a jump takes you up.",
        "value": "Hit second",
        "type": "mode",
        "modes": [
          "Hit second",
          "Useful hits",
          "Criticals"
        ]
      },
      {
        "name": "Chance %",
        "description": "For how many of your hits it picks the moment. The others are left as you click them.",
        "value": 85.0,
        "type": "number",
        "min": 5.0,
        "max": 100.0,
        "step": 5.0
      },
      {
        "name": "Let through %",
        "description": "How many of the bad clicks happen anyway. With 0 you never hit a flashing enemy, which looks like a machine.",
        "value": 15.0,
        "type": "number",
        "min": 0.0,
        "max": 100.0,
        "step": 5.0
      },
      {
        "name": "Wait for hit (ms)",
        "description": "How long you wait for the enemy to hit first. If they do not, you start. 50 ms are one tick.",
        "value": 400.0,
        "type": "number",
        "min": 0.0,
        "max": 2000.0,
        "step": 50.0,
        "shownWhen": {
          "Mode": [
            "Hit second"
          ]
        }
      },
      {
        "name": "Wait variation %",
        "description": "How much longer or shorter each wait is. With 0 it is always the same, which looks like a machine.",
        "value": 25.0,
        "type": "number",
        "min": 0.0,
        "max": 100.0,
        "step": 5.0,
        "shownWhen": {
          "Mode": [
            "Hit second"
          ]
        }
      },
      {
        "name": "Also mobs",
        "description": "Picks the moment for zombies and other mobs too, not only for players.",
        "value": true,
        "type": "boolean"
      }
    ]
  },
  {
    "name": "HUD",
    "category": "RENDER",
    "description": "Lists the active modules on screen.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Side",
        "description": "Which side of the screen the list is on.",
        "value": "Right",
        "type": "mode",
        "modes": [
          "Left",
          "Right"
        ]
      },
      {
        "name": "Background",
        "description": "Puts the names on a dark block like in this menu.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Size %",
        "description": "How big the list is.",
        "value": 90.0,
        "type": "number",
        "min": 50.0,
        "max": 150.0,
        "step": 10.0
      },
      {
        "name": "Margin",
        "description": "How far the list is from the edge of the screen.",
        "value": 8.0,
        "type": "number",
        "min": 0.0,
        "max": 60.0,
        "step": 1.0
      },
      {
        "name": "Presets",
        "description": "Chooses the HUD color preset.",
        "value": "Default",
        "type": "mode",
        "modes": [
          "Default",
          "Grayscale"
        ]
      }
    ]
  },
  {
    "name": "ItemESP",
    "category": "RENDER",
    "description": "Shows dropped iron, gold, diamonds and emeralds.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Iron",
        "description": "Shows dropped iron ingots.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Gold",
        "description": "Shows dropped gold ingots.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Diamonds",
        "description": "Shows dropped diamonds.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Emeralds",
        "description": "Shows dropped emeralds.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Show amount",
        "description": "Writes how many lie there, also when they are not one stack.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Count together (blocks)",
        "description": "Items of the same kind this close to each other get one box and one number. 0 only counts single stacks.",
        "value": 0.5,
        "type": "number",
        "min": 0.0,
        "max": 3.0,
        "step": 0.1
      }
    ]
  },
  {
    "name": "KB Delay",
    "category": "COMBAT",
    "description": "Holds knockback back until it throws you less.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Until",
        "description": "Next hit: two hits throw you only once. Landing: hits in the air wait for the ground. Time is up: just later, not less.",
        "value": "Next hit",
        "type": "mode",
        "modes": [
          "Next hit",
          "Landing",
          "Time is up"
        ]
      },
      {
        "name": "Longest wait (ms)",
        "description": "Then the knockback comes anyway. In a fight, hits are 500 ms apart or a bit more, so Next hit needs about 600.",
        "value": 600.0,
        "type": "number",
        "min": 20.0,
        "max": 800.0,
        "step": 10.0
      },
      {
        "name": "Variation %",
        "description": "How much shorter the longest wait can get, so that it is not always the same.",
        "value": 15.0,
        "type": "number",
        "min": 0.0,
        "max": 60.0,
        "step": 5.0
      },
      {
        "name": "Chance %",
        "description": "How many hits get delayed. Everything else from the server waits too, so to it this looks like lag.",
        "value": 60.0,
        "type": "number",
        "min": 5.0,
        "max": 100.0,
        "step": 5.0
      }
    ]
  },
  {
    "name": "KB Displace",
    "category": "COMBAT",
    "description": "Flicks your aim right before a hit to steer the knockback.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Direction",
        "description": "Where to push the target. Void aims exactly where they fall, Left and Right straight to the side.",
        "value": "Void",
        "type": "mode",
        "modes": [
          "Void",
          "Left",
          "Right",
          "Random"
        ]
      },
      {
        "name": "Void mode on flat",
        "description": "What Void does when there is no fall within reach.",
        "value": "Random",
        "type": "mode",
        "modes": [
          "Off",
          "Left",
          "Right",
          "Random"
        ]
      },
      {
        "name": "Void range",
        "description": "How far around the target Void looks for a fall, in blocks.",
        "value": 6.0,
        "type": "number",
        "min": 2.0,
        "max": 12.0,
        "step": 1.0
      },
      {
        "name": "Only near edges",
        "description": "Leaves hits alone unless the target is close to a fall.",
        "value": false,
        "type": "boolean"
      },
      {
        "name": "Edge distance",
        "description": "How close to a fall counts as near, in blocks.",
        "value": 4.0,
        "type": "number",
        "min": 1.0,
        "max": 8.0,
        "step": 1.0
      },
      {
        "name": "Max turn",
        "description": "How far it may turn. Straight to the side is 90 degrees. Less is harder to notice, but pushes less.",
        "value": 180.0,
        "type": "number",
        "min": 5.0,
        "max": 180.0,
        "step": 1.0
      },
      {
        "name": "Angle variation",
        "description": "How much the direction differs from hit to hit, in degrees.",
        "value": 3.0,
        "type": "number",
        "min": 0.0,
        "max": 10.0,
        "step": 0.5
      },
      {
        "name": "Chance %",
        "description": "How many of your hits get displaced.",
        "value": 80.0,
        "type": "number",
        "min": 5.0,
        "max": 100.0,
        "step": 5.0
      },
      {
        "name": "Turn in (ticks)",
        "description": "How long it takes to turn before the hit, sometimes a tick longer. It starts slowly. 1 turns all at once. The hit waits for it.",
        "value": 2.0,
        "type": "number",
        "min": 1.0,
        "max": 5.0,
        "step": 1.0
      },
      {
        "name": "Turn back (ticks)",
        "description": "How long it takes to turn back. With 1 the hit has the target in the crosshair again. More looks smoother, but strict anticheats may see you hit someone you do not look at.",
        "value": 1.0,
        "type": "number",
        "min": 1.0,
        "max": 4.0,
        "step": 1.0
      },
      {
        "name": "Curve %",
        "description": "How far the turn strays up and down. Different every time.",
        "value": 100.0,
        "type": "number",
        "min": 0.0,
        "max": 300.0,
        "step": 10.0
      },
      {
        "name": "Never leave target",
        "description": "Turns only as far as the crosshair stays on the target. Safest, but barely moves anyone.",
        "value": false,
        "type": "boolean"
      },
      {
        "name": "W-tap after hits",
        "description": "Lets go of W for a moment after a hit. Only the first hit of a sprint has knockback to steer. Sprint Reset does it instead while that is on.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Silent",
        "description": "Only the server sees the turn. Your own screen stays still.",
        "value": true,
        "type": "boolean"
      }
    ]
  },
  {
    "name": "No Hit Delay",
    "category": "COMBAT",
    "description": "Lets you hit again right after a miss.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Chance %",
        "description": "How many of your misses get no delay. Without the module, every miss blocks your clicks for half a second.",
        "value": 100.0,
        "type": "number",
        "min": 5.0,
        "max": 100.0,
        "step": 5.0
      }
    ]
  },
  {
    "name": "NoHurtCam",
    "category": "PLAYER",
    "description": "Stops the camera from shaking when you take damage.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      }
    ]
  },
  {
    "name": "NoJumpDelay",
    "category": "MOVEMENT",
    "description": "Reduces the jump input delay to one tick while held.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      }
    ]
  },
  {
    "name": "ProjectileWarning",
    "category": "RENDER",
    "description": "Shows where projectiles land and warns if one hits you.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Show flight paths",
        "description": "Draws where everything in the air is going.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Show countdown",
        "description": "Writes what is about to hit you, and when.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Warning sound",
        "description": "Beeps before something hits you, faster the closer it gets.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Volume %",
        "description": "How loud the beeps are.",
        "value": 100.0,
        "type": "number",
        "min": 10.0,
        "max": 100.0,
        "step": 5.0
      },
      {
        "name": "Mark pearl landings",
        "description": "Shows where a flying pearl lands, and when.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Near miss (blocks)",
        "description": "Also warns about shots that miss you by this much.",
        "value": 0.4,
        "type": "number",
        "min": 0.0,
        "max": 2.0,
        "step": 0.1
      },
      {
        "name": "Fireball blast (blocks)",
        "description": "Also warns about fireballs that explode this close to you.",
        "value": 4.0,
        "type": "number",
        "min": 0.0,
        "max": 8.0,
        "step": 0.5
      },
      {
        "name": "Danger color",
        "description": "For everything that is going to hit you.",
        "value": "#FF5C5C",
        "type": "color"
      },
      {
        "name": "Top of block",
        "description": "When it lands on top of a block. A pearl is safe there.",
        "value": "#4CC38A",
        "type": "color"
      },
      {
        "name": "Side of block",
        "description": "When it hits the side or the bottom of a block, where you would fall.",
        "value": "#FFC145",
        "type": "color"
      },
      {
        "name": "Player hit",
        "description": "When it hits a player or mob. The line gets thicker and the target lights up.",
        "value": "#FF5C5C",
        "type": "color"
      },
      {
        "name": "No landing",
        "description": "When it ends in the void or too far away to tell.",
        "value": "#FFFFFF",
        "type": "color"
      }
    ]
  },
  {
    "name": "Sprint",
    "category": "MOVEMENT",
    "description": "Holds the sprint key for you.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      }
    ]
  },
  {
    "name": "Sprint Reset",
    "category": "COMBAT",
    "description": "Starts a new sprint after each hit, so that every hit has full knockback.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Mode",
        "description": "W Tap lets go of W, S Tap also steps back, Sneak taps sneak. No Stop keeps walking and only leaves out the sprint for one tick.",
        "value": "W Tap",
        "type": "mode",
        "modes": [
          "W Tap",
          "S Tap",
          "Sneak",
          "No Stop"
        ]
      },
      {
        "name": "Chance %",
        "description": "After how many of your hits it resets the sprint.",
        "value": 90.0,
        "type": "number",
        "min": 5.0,
        "max": 100.0,
        "step": 5.0
      },
      {
        "name": "Min delay (ms)",
        "description": "The shortest wait between the hit and the tap.",
        "value": 0.0,
        "type": "number",
        "min": 0.0,
        "max": 300.0,
        "step": 5.0
      },
      {
        "name": "Max delay (ms)",
        "description": "The longest wait between the hit and the tap.",
        "value": 80.0,
        "type": "number",
        "min": 0.0,
        "max": 300.0,
        "step": 5.0
      },
      {
        "name": "Min hold (ms)",
        "description": "The shortest tap. Short ones keep you faster.",
        "value": 50.0,
        "type": "number",
        "min": 50.0,
        "max": 300.0,
        "step": 5.0,
        "shownWhen": {
          "Mode": [
            "W Tap",
            "S Tap",
            "Sneak"
          ]
        }
      },
      {
        "name": "Max hold (ms)",
        "description": "The longest normal tap. Long ones keep you further away.",
        "value": 130.0,
        "type": "number",
        "min": 50.0,
        "max": 300.0,
        "step": 5.0,
        "shownWhen": {
          "Mode": [
            "W Tap",
            "S Tap",
            "Sneak"
          ]
        }
      },
      {
        "name": "Slow tap %",
        "description": "How often a tap takes up to 100 ms longer, like it happens to people.",
        "value": 8.0,
        "type": "number",
        "min": 0.0,
        "max": 50.0,
        "step": 1.0,
        "shownWhen": {
          "Mode": [
            "W Tap",
            "S Tap",
            "Sneak"
          ]
        }
      },
      {
        "name": "Also mobs",
        "description": "Taps after hits on zombies and other mobs too, not only on players.",
        "value": true,
        "type": "boolean"
      }
    ]
  },
  {
    "name": "Stair Jump",
    "category": "MOVEMENT",
    "description": "Jumps at the right moments while you walk up stairs, which is faster.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Chance %",
        "description": "How many of the good moments it uses.",
        "value": 95.0,
        "type": "number",
        "min": 5.0,
        "max": 100.0,
        "step": 5.0
      },
      {
        "name": "Min delay (ms)",
        "description": "The shortest it is late with a jump.",
        "value": 0.0,
        "type": "number",
        "min": 0.0,
        "max": 200.0,
        "step": 5.0
      },
      {
        "name": "Max delay (ms)",
        "description": "The longest it is late with a jump. More looks more human, but costs speed.",
        "value": 30.0,
        "type": "number",
        "min": 0.0,
        "max": 200.0,
        "step": 5.0
      },
      {
        "name": "Also slabs",
        "description": "Also jumps up stairs that are made of slabs.",
        "value": true,
        "type": "boolean"
      }
    ]
  },
  {
    "name": "Timer",
    "category": "MOVEMENT",
    "description": "Changes local game tick speed.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Speed",
        "description": "Game tick speed: 0.01–1.0 in 0.01 steps, then 1.1–2.0 in 0.1 steps.",
        "value": 1.0,
        "type": "number",
        "min": 0.01,
        "max": 2.0,
        "step": 0.01
      },
      {
        "name": "Require mouse",
        "description": "Only change speed while either mouse button is held.",
        "value": false,
        "type": "boolean"
      },
      {
        "name": "Require damage",
        "description": "Only change speed while the player is in the hurt animation.",
        "value": false,
        "type": "boolean"
      },
      {
        "name": "Require falling",
        "description": "Only change speed while falling and not standing on the ground.",
        "value": false,
        "type": "boolean"
      }
    ]
  },
  {
    "name": "Trajectories",
    "category": "RENDER",
    "description": "Shows where your bow, pearl or fireball will go.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Fireballs",
        "description": "Also shows the path while you hold a fireball.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Other players' aim",
        "description": "Shows where enemies would shoot too.",
        "value": false,
        "type": "boolean"
      },
      {
        "name": "Top of block",
        "description": "When it lands on top of a block. A pearl is safe there.",
        "value": "#4CC38A",
        "type": "color"
      },
      {
        "name": "Side of block",
        "description": "When it hits the side or the bottom of a block, where you would fall.",
        "value": "#FFC145",
        "type": "color"
      },
      {
        "name": "Player hit",
        "description": "When it hits a player or mob. The line gets thicker and the target lights up.",
        "value": "#FF5C5C",
        "type": "color"
      },
      {
        "name": "No landing",
        "description": "When it ends in the void or too far away to tell.",
        "value": "#FFFFFF",
        "type": "color"
      }
    ]
  },
  {
    "name": "Velocity",
    "category": "COMBAT",
    "description": "Takes less knockback by jumping or hitting back at the right moment.",
    "settings": [
      {
        "name": "Show in HUD",
        "description": "Shows this module in the list on your screen.",
        "value": true,
        "type": "boolean"
      },
      {
        "name": "Mode",
        "description": "Jump reset jumps towards the attacker, Reduce hits back at once. Smart reduces, and jumps when it cannot hit a player.",
        "value": "Smart",
        "type": "mode",
        "modes": [
          "Smart",
          "Jump reset",
          "Reduce",
          "Both"
        ]
      },
      {
        "name": "Jump chance %",
        "description": "How many hits get a jump reset. It needs you to sprint towards the attacker. Nobody times all of them.",
        "value": 60.0,
        "type": "number",
        "min": 5.0,
        "max": 100.0,
        "step": 5.0
      },
      {
        "name": "Perfect jumps %",
        "description": "How many of the jump resets come in exactly the right tick. The others come late.",
        "value": 80.0,
        "type": "number",
        "min": 5.0,
        "max": 100.0,
        "step": 5.0
      },
      {
        "name": "Ticks off",
        "description": "How many ticks late the other jumps are at most, mostly fewer. You are in the air by then, so a late one rarely helps. 0 makes all of them perfect.",
        "value": 2.0,
        "type": "number",
        "min": 0.0,
        "max": 5.0,
        "step": 1.0
      },
      {
        "name": "Reduce chance %",
        "description": "How many hits get reduced. Only works while you attack a player, because hitting mobs does not slow you down.",
        "value": 80.0,
        "type": "number",
        "min": 5.0,
        "max": 100.0,
        "step": 5.0
      },
      {
        "name": "Reduce hits",
        "description": "For how many ticks in a row it hits back. Every one takes 40% of the speed that is left.",
        "value": 1.0,
        "type": "number",
        "min": 1.0,
        "max": 3.0,
        "step": 1.0
      }
    ]
  }
];
