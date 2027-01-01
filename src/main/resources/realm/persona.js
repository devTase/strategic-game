"use strict";
/* Who the player is: the name and the picture. It also has the small pictures of all towns for the lists. */
const Persona = { isOpen: false };
{
  const box = document.getElementById("persona"), pic = (name, props) => Panel.picture(name, props);
  /** The other towns have a soldier in their own colour. */
  const RIVALS = ["SWORDSMAN", "ARCHER", "BERSERKER", "ROYAL_GUARD", "LONGBOWMAN", "MONK", "HAMMERER", "SPEARMAN", "HALBERDIER", "CROSSBOWMAN", "YEOMAN"];
  let face = null, frame = null, no = null;

  function open() {
    const { me } = Realm.state;
    Books.close(); Persona.isOpen = true; face = me.face; frame = Frames.own(); no = null; box.hidden = false; draw();
    const field = box.querySelector("input"); field.value = me.name;
    // The keyboard of a phone covers half of the window, so it waits for a tap.
    if (matchMedia("(pointer: coarse)").matches) return;
    field.focus(); field.select();
  }
  function close() { Persona.isOpen = false; box.hidden = true; }

  const nameOf = () => Realm.state.me.name ? Words.keep(Realm.state.me.name) : "You";
  const isPerson = picture => { const [type, name] = picture.split(":"); return type === "hero" || type === "unit" && !Figures.RIDERS.has(name) && !Figures.BODIES[name]; };
  /** The picture of a town in a frame with its colour. A person comes near, because the frame is small. */
  function badge(id, frame = id ? null : Frames.worn(Frames.own())) {
    const picture = id ? `unit:${RIVALS[id % RIVALS.length]}:${id}` : Realm.state.me.face;
    return h("span", { class: `badge ${isPerson(picture) ? "near" : ""} ${Frames.classOf(frame)}`, ink: colourOf(id) }, pic(picture), Frames.around(frame));
  }

  /** The button at the start of the bar. */
  const button = () => h("button", { class: "self", key: "self", title: "Your name and picture", onclick: open }, badge(0), h("b", {}, nameOf()));

  function groups() {
    const { heroes, beasts, persona } = Realm.rules, s = Realm.state;
    const own = new Set([...s.heroes.map(x => `hero:${x.id}`), ...s.pets.map(p => `pet:${beasts[p.beast].kind}`), s.me.face]);
    return [["Pictures", persona.faces.map(id => ({ id, hasIt: true }))],
      ["Heroes", Object.entries(heroes).map(([id, x]) => ({ id: `hero:${id}`, label: x.label, rarity: x.rarity }))],
      ["Companions", Object.values(beasts).map(x => ({ id: `pet:${x.kind}`, label: x.names[1], rarity: x.rarity }))]]
      .map(([label, list]) => [label, list.map(x => ({ ...x, hasIt: x.hasIt || own.has(x.id) }))]);
  }

  const choice = x => h("button", { key: x.id, type: "button", class: [x.rarity, !x.hasIt && "unknown"].filter(Boolean).join(" ") || null, disabled: !x.hasIt, "aria-pressed": String(x.id === face),
    "aria-label": x.label ?? x.id.split(":")[1].toLowerCase().replace("_", " "), title: x.hasIt ? x.label : `${x.label} is not with you yet`, onclick: () => { face = x.id; draw(); } }, pic(x.id));

  async function save(e) {
    e.preventDefault();
    const { me } = Realm.state, name = box.querySelector("input").value, isWorn = frame === Frames.own() || await Main.order("fair", "wear", ...frame ? [frame] : []);
    if (isWorn && (name === me.name && face === me.face || await Main.order("introduce", name, face))) { Sound.play("coin"); close(); }
    else { no = Main.refusal; draw(); }
  }

  function draw() {
    if (!Persona.isOpen || !Realm.state) return;
    patch(box, h("form", { class: "book persona", onsubmit: save },
      h("header", {}, h("h1", {}, "Your profile"), h("button", { type: "button", class: "plain close", onclick: close }, "Close")),
      h("div", { class: "self" }, h("span", { class: `badge ${Frames.classOf(Frames.worn(frame))}`, ink: colourOf(0) }, pic(face), Frames.around(Frames.worn(frame))),
        h("label", {}, no ? h("strong", { role: "alert" }, no) : h("span", {}, "Name"), h("input", { "aria-label": "Name", type: "text", maxlength: Realm.rules.persona.longest, autocomplete: "off", spellcheck: "false" })), h("button", { class: "main" }, "Save")),
      Frames.section(frame, id => { frame = id; draw(); }), groups().map(([label, list]) => h("section", { key: label }, h("h2", {}, label), h("div", { class: "faces", role: "group", "aria-label": label }, list.map(choice))))));
  }

  Object.assign(Persona, { open, close, draw, badge, button, nameOf });
}
