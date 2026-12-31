"use strict";
/* What only an admin can do: a hundred soldiers at once, and a town with everything in it. */
const Admin = {
  isOpen: false,
  box: document.getElementById("admin"),

  open() { Books.close(); this.isOpen = true; this.box.hidden = false; this.draw(); this.box.querySelector(".close")?.focus(); },
  close() { this.isOpen = false; this.box.hidden = true; },

  async order(...parts) { if (await Main.order(...parts)) Sound.play("order"); },

  draw() {
    if (!this.isOpen || !Realm.state) return;
    patch(this.box, h("div", { class: "book levy" },
      h("header", {}, h("h1", {}, "Admin"), h("button", { class: "plain close", onclick: () => this.close() }, "Close")),
      h("button", { class: "main", onclick: () => { this.order("complete"); this.close(); } }, "Build the complete town"),
      h("h2", {}, "100 soldiers"),
      h("ul", {}, Realm.state.levy.map(kind => h("li", { key: kind }, h("button", { onclick: () => this.order("levy", kind) }, Panel.picture(`unit:${kind}`), h("span", {}, Realm.rules.kinds[kind].label)))))));
  },
};
