"use strict";
/* The soldiers of the castle who walk on the walls and in the town, in 3D. patrol.js decides where they go. */
Town3.guests.moving.push((show, now) => {
  for (const w of Patrol.advance(now)) {
    if (!Town3.Folk.has(w)) continue;
    const site = Patrol.wallOf(w), up = site ? Town3.walls.floorOf(site.structure, Art.styleOf(Realm.state.age)) : null;
    show.person(`patrol ${w.id}`, w.kind, w.x, w.y, { turn: w.angle, clip: w.isWalking ? "WALK" : "STAND", owner: 0, up });
  }
});
