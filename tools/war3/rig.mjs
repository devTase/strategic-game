/* Reads the free models: meshes in their rest pose, skeletons and clips. All of it is in metres, Y is up, and everybody looks to +Z. */
import { NodeIO } from '@gltf-transform/core';
import { ALL_EXTENSIONS } from '@gltf-transform/extensions';
import sharp from 'sharp';
import { Matrix4, Quaternion, Vector3 } from 'three';

const io = new NodeIO().registerExtensions(ALL_EXTENSIONS);
export const V = (x, y, z) => new Vector3(x, y, z);
const worldOf = node => new Matrix4().fromArray(node.getWorldMatrix());

export async function open(file) {
  const root = (await io.read(file)).getRoot();
  return { root, nodes: new Map(root.listNodes().map(n => [n.getName(), n])) };
}

/** The bones with their place and turn in the rest pose. {@code scale} makes the model as large as a real one. */
export function skeleton({ root, nodes }, scale = 1) {
  const bones = new Map();
  for (const joint of root.listSkins()[0].listJoints()) {
    const p = V(), q = new Quaternion(), s = V(); worldOf(joint).decompose(p, q, s);
    const parent = joint.getParentNode();
    bones.set(joint.getName(), { at: p.multiplyScalar(scale), turn: q, parent: parent && nodes.has(parent.getName()) ? parent.getName() : null });
  }
  return bones;
}

/** All triangles of a model in the rest pose, with the light and dark places of its picture. */
export async function mesh(model, { scale = 1, isWanted = () => true, picture = null } = {}) {
  const skin = model.root.listSkins()[0], joints = skin.listJoints(), inverse = skin.getInverseBindMatrices(), parts = [];
  const rest = joints.map((j, i) => worldOf(j).multiply(new Matrix4().fromArray(inverse.getElement(i, []))));
  for (const primitive of model.root.listMeshes().flatMap(m => isWanted(m.getName()) ? m.listPrimitives() : [])) {
    const get = name => primitive.getAttribute(name), count = get('POSITION').getCount(), vertices = [];
    for (let i = 0; i < count; i++) {
      const index = get('JOINTS_0').getElement(i, []), weight = get('WEIGHTS_0').getElement(i, []), sum = weight.reduce((a, b) => a + b, 0) || 1;
      const at = V(0, 0, 0), raw = V(...get('POSITION').getElement(i, [])), up = V(0, 0, 0), normal = V(...get('NORMAL').getElement(i, []));
      index.forEach((j, k) => { at.addScaledVector(raw.clone().applyMatrix4(rest[j]), weight[k] / sum); up.addScaledVector(normal.clone().transformDirection(rest[j]), weight[k] / sum); });
      vertices.push({ at: at.multiplyScalar(scale), normal: up.normalize(), uv: get('TEXCOORD_0')?.getElement(i, []) ?? [0, 0], bones: index.map((j, k) => [joints[j].getName(), weight[k] / sum]).filter(b => b[1] > 0) });
    }
    parts.push({ vertices, faces: [...primitive.getIndices().getArray()], material: primitive.getMaterial()?.getName() });
  }
  if (picture) await shade(parts, picture);
  return parts;
}

/** Gives each vertex the colour of the picture at its place. */
async function shade(parts, picture) {
  const { data, info } = await sharp(picture).resize(512, 512).removeAlpha().raw().toBuffer({ resolveWithObject: true });
  const wrap = x => ((x % 1) + 1) % 1;
  for (const v of parts.flatMap(p => p.vertices)) {
    const i = (Math.min(511, wrap(v.uv[1]) * 512 | 0) * 512 + Math.min(511, wrap(v.uv[0]) * 512 | 0)) * info.channels;
    v.colour = [data[i] / 255, data[i + 1] / 255, data[i + 2] / 255];
  }
}

// --- Clips

const mix = (a, b, t) => a.map((x, i) => x + (b[i] - x) * t);
function sample(sampler, time, isTurn) {
  const input = sampler.getInput(), output = sampler.getOutput(), times = input.getArray(), last = times.length - 1;
  let i = 0; while (i < last - 1 && times[i + 1] <= time) i++;
  const t = last ? Math.max(0, Math.min(1, (time - times[i]) / (times[i + 1] - times[i]))) : 0, a = output.getElement(i, []), b = output.getElement(Math.min(last, i + 1), []);
  return isTurn ? new Quaternion(...a).slerp(new Quaternion(...b), t).toArray() : mix(a, b, t);
}

export function clip({ root }, name) {
  const found = root.listAnimations().find(a => a.getName() === name);
  if (!found) throw new Error(`No clip ${name}`);
  const channels = new Map();
  for (const c of found.listChannels()) { const key = c.getTargetNode().getName(); channels.set(key, { ...channels.get(key), [c.getTargetPath()]: c.getSampler() }); }
  return { channels, length: Math.max(...found.listSamplers().map(s => s.getInput().getMax([])[0])) };
}

/** The place and the turn of each node at this time. */
export function worldsAt({ root, nodes }, { channels }, time) {
  const worlds = new Map(), of = node => {
    if (worlds.has(node)) return worlds.get(node);
    const c = channels.get(node.getName()) ?? {}, parent = node.getParentNode();
    const local = new Matrix4().compose(
      V(...(c.translation ? sample(c.translation, time) : node.getTranslation())),
      new Quaternion(...(c.rotation ? sample(c.rotation, time, true) : node.getRotation())),
      V(...(c.scale ? sample(c.scale, time) : node.getScale())));
    const world = parent ? of(parent).clone().multiply(local) : local;
    worlds.set(node, world);
    return world;
  };
  for (const joint of root.listSkins()[0].listJoints()) of(joint);
  return name => { const p = V(), q = new Quaternion(); worlds.get(nodes.get(name)).decompose(p, q, V()); return { at: p, turn: q }; };
}
