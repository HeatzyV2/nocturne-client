import { api, apiBlob } from '../api.js'
import { clear, confirmDialog, fail, h, modal, num, pageHead, table, toast } from '../ui.js'

// Cape creator. A cape texture uses the Minecraft layout (64×32, or any 2:1 multiple for HD); a taller image
// holds animation frames stacked top to bottom. The preview draws the front and back of the cape from frame 0.
const WIDTHS = [64, 128, 256, 512, 1024]

function layoutOf(img) {
  const w = img.naturalWidth, hgt = img.naturalHeight
  if (!WIDTHS.includes(w)) return { error: `Width must be ${WIDTHS.join(', ')} px (this image is ${w} px wide)` }
  const frameH = w / 2
  if (hgt % frameH !== 0) return { error: `Height must be a multiple of ${frameH} px (this image is ${hgt} px tall)` }
  return { frames: hgt / frameH, frameW: w, frameH }
}

// Front (x 1..11) and back (x 12..22) of the cape, y 1..17 in 64×32 units, drawn pixelated.
function capeCanvas(img, { frames = 1, frameH, fps = 10, scale = 6 }) {
  const cv = h('canvas', { width: 10 * scale * 2 + scale * 2, height: 16 * scale, class: 'cape-pv' })
  const g = cv.getContext('2d')
  g.imageSmoothingEnabled = false
  const u = img.naturalWidth / 64
  const fh = frameH ?? img.naturalWidth / 2
  let frame = 0
  const draw = () => {
    g.clearRect(0, 0, cv.width, cv.height)
    const oy = frame * fh
    g.drawImage(img, 1 * u, oy + 1 * u, 10 * u, 16 * u, 0, 0, 10 * scale, 16 * scale)
    g.drawImage(img, 12 * u, oy + 1 * u, 10 * u, 16 * u, 10 * scale + scale * 2, 0, 10 * scale, 16 * scale)
  }
  draw()
  if (frames > 1) {
    const t = setInterval(() => {
      if (!cv.isConnected && frame > 0) { clearInterval(t); return }
      frame = (frame + 1) % frames
      draw()
    }, 1000 / fps)
  }
  return cv
}

// The panel's CSP allows data: images but not blob: ones, so files and fetched textures become data URLs.
function dataUrl(blob) {
  return new Promise((ok, ko) => {
    const r = new FileReader()
    r.onload = () => ok(r.result)
    r.onerror = () => ko(new Error('Image could not be read'))
    r.readAsDataURL(blob)
  })
}

function loadImage(src) {
  return new Promise((ok, ko) => {
    const img = new Image()
    img.onload = () => ok(img)
    img.onerror = () => ko(new Error('Image could not be loaded'))
    img.src = src
  })
}

export default async function render(root, { can }) {
  const w = can('cosmetics.write')
  const list = h('div', null)

  // Creator
  let picked = null
  const name = h('input', { type: 'text', maxlength: 48, placeholder: 'Cape name, e.g. Nocturne Blue' })
  const fps = h('input', { type: 'number', min: 1, max: 30, step: 1, value: '10' })
  const fpsField = h('div', { class: 'field', style: { display: 'none' } }, h('label', null, 'Animation speed (frames per second)'), fps)
  const info = h('div', { class: 'faint' }, 'PNG in the Minecraft cape layout: 64×32, or 128×64 / 256×128… for HD. A taller image is an animated cape (frames stacked vertically).')
  const preview = h('div', { class: 'preview', style: { textAlign: 'center', minHeight: '96px', display: 'flex', alignItems: 'center', justifyContent: 'center' } }, h('span', { class: 'faint' }, 'Preview'))
  const createBtn = h('button', { class: 'btn primary', disabled: true, onclick: () => create() }, 'Create cape')

  async function pick(file) {
    if (!file) return
    if (file.type !== 'image/png') { toast('The cape must be a PNG image', 'err'); return }
    try {
      const img = await dataUrl(file).then(loadImage)
      const lay = layoutOf(img)
      if (lay.error) { toast(lay.error, 'err', 6000); return }
      picked = { file, img, lay }
      if (!name.value.trim()) name.value = file.name.replace(/\.png$/i, '').replace(/[_-]+/g, ' ').replace(/\b\w/g, (m) => m.toUpperCase())
      fpsField.style.display = lay.frames > 1 ? '' : 'none'
      clear(preview).append(capeCanvas(img, { ...lay, fps: Number(fps.value) || 10 }))
      clear(info).append(`${file.name} · ${img.naturalWidth}×${img.naturalHeight}${lay.frames > 1 ? ` · ${lay.frames} frames` : ''}`)
      createBtn.disabled = false
    } catch (e) { fail(e) }
  }

  async function create() {
    if (!picked) return
    if (!name.value.trim()) { toast('Give the cape a name', 'err'); return }
    const fd = new FormData()
    fd.append('file', picked.file)
    fd.append('name', name.value.trim())
    fd.append('fps', String(Math.round(Number(fps.value) || 10)))
    createBtn.disabled = true
    try {
      const c = await api('POST', '/cosmetics/capes', fd, true)
      toast(`${c.name} created`, 'ok')
      picked = null
      name.value = ''
      fpsField.style.display = 'none'
      clear(preview).append(h('span', { class: 'faint' }, 'Preview'))
      clear(info).append('Cape published: every Nocturne player can now wear it from the Wardrobe. Drop another image to create the next one.')
      load()
    } catch (e) { fail(e); createBtn.disabled = false }
  }

  const fileInput = h('input', { type: 'file', accept: 'image/png', style: { display: 'none' }, onchange: (e) => pick(e.target.files[0]) })
  const drop = h('div', { class: 'drop' }, 'Drop a cape image here or ', h('a', { href: '#', onclick: (e) => { e.preventDefault(); fileInput.click() } }, 'browse'), fileInput)
  drop.addEventListener('dragover', (e) => { e.preventDefault(); drop.classList.add('over') })
  drop.addEventListener('dragleave', () => drop.classList.remove('over'))
  drop.addEventListener('drop', (e) => { e.preventDefault(); drop.classList.remove('over'); pick(e.dataTransfer.files[0]) })

  const creator = h('div', { class: 'card' },
    h('h3', null, 'New cape'),
    h('div', { class: 'row' },
      h('div', null, drop, h('div', { class: 'sp' }), info),
      h('div', null,
        preview,
        h('div', { class: 'field' }, h('label', null, 'Name'), name),
        fpsField,
        createBtn)))

  // Catalogue
  async function load() {
    try {
      const all = (await api('GET', '/cosmetics')).filter((c) => c.type === 'cape')
      clear(list).append(table([
        { label: 'Cape', render: (c) => thumb(c) },
        { label: 'Name', render: (c) => h('div', null, h('b', null, c.name), h('div', { class: 'faint mono' }, c.id)) },
        { label: 'Texture', render: (c) => `${c.frameW}×${c.frameH}${c.frames > 1 ? ` · ${c.frames} frames @ ${c.fps} fps` : ''}` },
        { label: 'Wearing', render: (c) => num(c.wearing) },
        { label: '', render: (c) => (w ? h('div', { class: 'flex' },
          h('button', { class: 'btn sm', onclick: () => edit(c) }, 'Edit'),
          h('button', { class: 'btn sm danger', onclick: () => remove(c) }, 'Delete')) : null) },
      ], all, { empty: 'No capes yet. Drop a cape image above to create the first one.' }))
    } catch (e) { fail(e) }
  }

  function thumb(c) {
    const box = h('div', { style: { minWidth: '50px' } })
    apiBlob(c.textureUrl.replace(/^\/api\/v1/, '')).then(dataUrl).then(loadImage).then((img) => box.append(capeCanvas(img, { ...c, scale: 2 }))).catch(() => box.append(h('span', { class: 'faint' }, '—')))
    return box
  }

  function edit(c) {
    const n = h('input', { type: 'text', value: c.name, maxlength: 48 })
    const f = h('input', { type: 'number', min: 1, max: 30, step: 1, value: String(c.fps) })
    modal({ title: `Edit ${c.name}`,
      body: h('div', null,
        h('div', { class: 'field' }, h('label', null, 'Name'), n),
        c.frames > 1 ? h('div', { class: 'field' }, h('label', null, 'Animation speed (fps)'), f) : null),
      actions: [{ label: 'Cancel' }, { label: 'Save', kind: 'primary', run: async () => {
        await api('PATCH', `/cosmetics/${encodeURIComponent(c.id)}`, { name: n.value.trim(), fps: Math.round(Number(f.value) || c.fps) })
        toast('Saved', 'ok'); load()
      } }] })
  }

  async function remove(c) {
    if (!(await confirmDialog('Delete cape', `Delete ${c.name}? It is taken off the ${c.wearing} player(s) wearing it.`, { danger: true, label: 'Delete' }))) return
    try { await api('DELETE', `/cosmetics/${encodeURIComponent(c.id)}`); toast('Deleted', 'ok'); load() } catch (e) { fail(e) }
  }

  root.append(
    pageHead('Capes', 'Every cape published here is free for all Nocturne players, in the in-game Wardrobe. Nocturne players see each other\'s capes.'),
    w ? creator : null,
    h('div', { class: 'sp' }),
    list)
  await load()
}
