"use strict";
/* The settings and the help in the menu. The help tells what the mouse, the fingers and the keys do, and it is closed until the player asks for it. */
const Help = {
  isOpen: false,
  MOUSE: [
    ["Click", "Select. Drag for a group, two clicks for all of the same type"],
    ["Right click", "Order: walk, gather, build, attack. For a building: where new units go"],
    ["Drag with the right button", "Move the map. Also with the arrows or two fingers"],
    ["Drag with both buttons", "Turn the camera in 3D. Hold the right button first"],
    ["Wheel, pinch, + −", "Zoom"],
    ["March, then click", "Soldiers fight every enemy on the way"],
    ["Wall, then drag", "Build a line of pieces. It holds on to towers and other walls. Two clicks do the same"],
    ["Right click on your galleon", "Soldiers and heroes go on board. Then right click on land, and the ship brings them there"],
    ["L and I", "Your companions, and the museum with your maps and medals"],
    ["Gate on a wall", "Your people and your friends walk through it"],
    ["World, Ranking", "All towns. A click on a name shows the town"],
    ["N", "The other towns: truces, alliances and gifts"],
    ["Cart or merchant ship", "Right click on the market or the dock of a town at peace"],
    ["Right click on your own trader", "Soldiers walk with it and protect it"],
    ["Boat, then right click on fish", "It catches them and brings them to the dock"],
    ["Right click on a watch tower, wall, gate or castle", "Soldiers on foot go up and guard it. A watch tower shoots only then"],
    ["Q to B", "The orders of what you selected. With Shift: 5 units, or more than one building"],
    ["H", "Town center"],
    ["Y", "Your heroes, their things and the chests"],
    ["Treasure chest", "Send a hero to it with the right button"],
    ["Dungeon", "Send a hero with soldiers into it. Choose the doors, and use the war cry when it is dangerous"],
    ["U", "The dungeons and your relics"],
    ["J", "The arena. 1 is the great blow, 2 is the shield"],
    [".", "Next villager without work"],
    ["Control + 1 to 4", "The selection is a squad. Its number selects it again"],
    ["Control + 5 to 9", "Remember a group in the same way"],
    ["M", "Missions for your squads"],
    ["O", "The merchant, the gift and the tasks of the day"],
    ["P", "Pause"],
    ["K", "Sound and music off or on"],
  ],
  FINGERS: [
    ["One finger", "Move the map"],
    ["Two fingers", "Zoom. In 3D, turn them to turn the camera"],
    ["Tap", "Select. Two taps select all of the same type"],
    ["People, then tap", "Order: walk, gather, build, repair or attack"],
    ["Hold still, then lift", "Order for your own things too: guard a tower, bring goods home, go on board"],
    ["People with +", "Tap more people to add them. One more tap takes them out"],
    ["Hold on people", "Add them without the button"],
    ["Hold, then move", "Select a group"],
    ["Flag", "Choose a building, tap its flag, then the place where new people go"],
    ["Building, then tap", "It follows your finger and stands where you lift it"],
    ["Wall, then move", "Build a line of pieces. It holds on to towers and other walls"],
    ["Hold an order", "Its price and what it does"],
    ["March, then tap", "Soldiers fight every enemy on the way"],
    ["In a great battle", "Tap a battalion, then the ground or an enemy. Hold, then move, to choose more battalions"],
    ["Treasure chest", "Send a hero to it"],
    ["Dungeon", "Send a hero with soldiers into it. Choose the doors, and use the war cry when it is dangerous"],
    ["Cart or merchant ship", "Hold on the market or the dock of a town at peace"],
  ],
  /** A screen for fingers gets the help for fingers. */
  lines: () => matchMedia("(pointer: coarse)").matches ? Help.FINGERS : Help.MOUSE,
  part(again) {
    const turn = () => { this.isOpen = !this.isOpen; again(); };
    return h("div", { class: "help-of" }, h("button", { class: "unfold", "aria-expanded": String(this.isOpen), onclick: turn }, "Help"),
      this.isOpen && h("dl", {}, this.lines().flatMap(([a, b]) => [h("dt", {}, a), h("dd", {}, b)])));
  },

  /** Each setting is one line: its name, and what the player can choose. */
  settings(again) {
    const mute = h("button", { class: "mute", "aria-pressed": String(Sound.isOn), onclick: () => { Sound.toggle(); again(); } }, Sound.isOn ? "Sound on" : "Sound off");
    const styles = [["AMBIENT", "Ambient"], ["LOFI", "Lofi"], ["FOLK", "Medieval"]].map(([id, label]) => [label, Music.style === id, () => { Music.style = id; again(); }]);
    const tongues = [["pt", "Português"], ["en", "English"]].map(([id, label]) => [Words.keep(label), Words.language === id, () => Words.language !== id && Words.turn(id)]);
    return h("div", { class: "settings" }, this.volume("effects", "Sounds"), this.volume("music", "Music"),
      this.choice("Style of the music", styles), this.choice("Language", tongues), mute);
  },

  volume(name, label) {
    const set = e => { Sound.set(name, e.target.value / 100); document.querySelector("#menu .mute").textContent = Words.say("Sound on"); };
    return h("label", {}, h("span", {}, label), h("input", { type: "range", min: 0, max: 100, step: 5, value: Math.round(Sound.volume[name] * 100), oninput: set, onchange: () => name === "effects" && Sound.play("coin") }));
  },

  choice(label, list) {
    return h("div", { class: "setting" }, h("span", { "aria-hidden": "true" }, label), h("div", { class: "speeds", role: "group", "aria-label": label },
      list.map(([name, isChosen, choose]) => h("button", { "aria-pressed": String(isChosen), onclick: choose }, name))));
  },
};
