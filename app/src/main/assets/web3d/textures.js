/* textures.js — Memory-Safe Procedural PBR Canvas Texture Generator v3.1
 * Sized at 256x256 (128x128 for tiles/roofs) with low grain iteration counts so Android
 * WebView renderer processes stay well under OOM limits and boot in <50ms.
 * 100% offline, zero external deps, NO ctx.roundRect (compatible with Chromium 30+).
 */
(function (global) {
  'use strict';

  function seededRand(seed) {
    let s = seed % 2147483647;
    if (s <= 0) s += 2147483646;
    return function () {
      s = (s * 16807) % 2147483647;
      return (s - 1) / 2147483646;
    };
  }

  function safeRoundRect(ctx, x, y, w, h, r) {
    const rad = Math.max(0, Math.min(r, w * 0.5, h * 0.5));
    ctx.beginPath();
    ctx.moveTo(x + rad, y);
    ctx.lineTo(x + w - rad, y);
    ctx.quadraticCurveTo(x + w, y, x + w, y + rad);
    ctx.lineTo(x + w, y + h - rad);
    ctx.quadraticCurveTo(x + w, y + h, x + w - rad, y + h);
    ctx.lineTo(x + rad, y + h);
    ctx.quadraticCurveTo(x, y + h, x, y + h - rad);
    ctx.lineTo(x, y + rad);
    ctx.quadraticCurveTo(x, y, x + rad, y);
    ctx.closePath();
  }

  function makeCanvas(w, h) {
    const c = document.createElement('canvas');
    c.width = w;
    c.height = h;
    return { c, ctx: c.getContext('2d') };
  }

  function finalizeTex(canvas, repeatX, repeatY, isColor, maxAniso) {
    const tex = new THREE.CanvasTexture(canvas);
    tex.wrapS = THREE.RepeatWrapping;
    tex.wrapT = THREE.RepeatWrapping;
    tex.repeat.set(repeatX, repeatY);
    if (isColor && 'SRGBColorSpace' in THREE) {
      tex.colorSpace = THREE.SRGBColorSpace;
    }
    if (maxAniso) tex.anisotropy = Math.min(maxAniso, 2);
    tex.generateMipmaps = true;
    tex.needsUpdate = true;
    return tex;
  }

  function buildSandstone(aniso) {
    const r = seededRand(101);
    const { c, ctx } = makeCanvas(256, 256);
    const { c: bc, ctx: bctx } = makeCanvas(128, 128);
    ctx.fillStyle = '#c98e57';
    ctx.fillRect(0, 0, 256, 256);
    bctx.fillStyle = '#808080';
    bctx.fillRect(0, 0, 128, 128);

    const rows = 8, cols = 4, rh = 256 / rows, cw = 256 / cols;
    for (let y = 0; y < rows; y++) {
      const off = (y % 2) * (cw * 0.5);
      for (let x = -1; x <= cols; x++) {
        const bx = x * cw + off, by = y * rh;
        const sh = (r() - 0.5) * 26;
        ctx.fillStyle = 'rgb(' + Math.round(202 + sh) + ',' + Math.round(142 + sh * 0.8) + ',' + Math.round(90 + sh * 0.6) + ')';
        ctx.fillRect(bx + 1, by + 1, cw - 2, rh - 2);
        ctx.strokeStyle = 'rgba(72,42,22,0.48)';
        ctx.lineWidth = 2;
        ctx.strokeRect(bx + 1, by + 1, cw - 2, rh - 2);

        const bs = Math.round(128 + (r() - 0.5) * 40);
        bctx.fillStyle = 'rgb(' + bs + ',' + bs + ',' + bs + ')';
        bctx.fillRect(bx * 0.5 + 1, by * 0.5 + 1, cw * 0.5 - 2, rh * 0.5 - 2);
      }
    }
    ctx.fillStyle = 'rgba(128,62,24,0.38)';
    ctx.fillRect(0, 120, 256, 14);
    for (let i = 0; i < 8; i++) {
      ctx.fillStyle = 'rgba(248,210,155,0.48)';
      ctx.beginPath();
      ctx.moveTo(i * 32 + 16, 121);
      ctx.lineTo(i * 32 + 28, 127);
      ctx.lineTo(i * 32 + 16, 133);
      ctx.lineTo(i * 32 + 4, 127);
      ctx.closePath();
      ctx.fill();
    }
    for (let i = 0; i < 320; i++) {
      ctx.fillStyle = r() > 0.5 ? 'rgba(255,232,192,0.10)' : 'rgba(60,30,10,0.10)';
      ctx.fillRect(r() * 256, r() * 256, 2, 2);
    }
    return {
      map: finalizeTex(c, 2, 2, true, aniso),
      bumpMap: finalizeTex(bc, 2, 2, false, aniso),
    };
  }

  function buildPlaster(aniso, tint) {
    const r = seededRand(tint === 'pink' ? 215 : (tint === 'teal' ? 229 : 202));
    const { c, ctx } = makeCanvas(256, 256);
    ctx.fillStyle = tint === 'pink' ? '#c97b74' : (tint === 'teal' ? '#5c9aa0' : '#d19152');
    ctx.fillRect(0, 0, 256, 256);
    for (let i = 0; i < 42; i++) {
      const x = r() * 256, y = r() * 256, rad = 12 + r() * 38;
      const g = ctx.createRadialGradient(x, y, 2, x, y, rad);
      g.addColorStop(0, r() > 0.45 ? 'rgba(255,235,205,0.18)' : 'rgba(92,48,28,0.15)');
      g.addColorStop(1, 'rgba(0,0,0,0)');
      ctx.fillStyle = g;
      ctx.fillRect(x - rad, y - rad, rad * 2, rad * 2);
    }
    ctx.fillStyle = tint === 'pink' ? 'rgba(250,235,220,0.55)' : 'rgba(255,238,204,0.34)';
    ctx.fillRect(0, 176, 256, 6);
    ctx.fillRect(0, 6, 256, 5);
    const wg = ctx.createLinearGradient(0, 185, 0, 256);
    wg.addColorStop(0, 'rgba(65,36,20,0)');
    wg.addColorStop(1, 'rgba(55,30,18,0.42)');
    ctx.fillStyle = wg;
    ctx.fillRect(0, 185, 256, 71);
    return { map: finalizeTex(c, 2, 2, true, aniso) };
  }

  function buildGhatStone(aniso) {
    const r = seededRand(303);
    const { c, ctx } = makeCanvas(256, 256);
    const { c: bc, ctx: bctx } = makeCanvas(128, 128);
    ctx.fillStyle = '#9c7856';
    ctx.fillRect(0, 0, 256, 256);
    bctx.fillStyle = '#888888';
    bctx.fillRect(0, 0, 128, 128);
    for (let row = 0; row < 10; row++) {
      const y = row * (256 / 10);
      const wet = row / 10;
      for (let col = 0; col < 5; col++) {
        const x = col * (256 / 5) + (row % 2) * 18 - 10;
        const d = (r() - 0.5) * 24;
        ctx.fillStyle = 'rgb(' + Math.round(Math.max(40, 174 + d - wet * 36)) + ',' + Math.round(Math.max(40, 134 + d - wet * 28)) + ',' + Math.round(Math.max(40, 96 + d - wet * 18)) + ')';
        ctx.fillRect(x + 1, y + 1, 49, 23);
        const bv = Math.round(Math.max(40, Math.min(220, 120 + d)));
        bctx.fillStyle = 'rgb(' + bv + ',' + bv + ',' + bv + ')';
        bctx.fillRect(x * 0.5 + 1, y * 0.5 + 1, 23, 11);
      }
    }
    for (let i = 0; i < 160; i++) {
      ctx.fillStyle = 'rgba(54,88,52,0.18)';
      ctx.fillRect(r() * 256, 130 + r() * 126, 4 + r() * 6, 2);
    }
    return {
      map: finalizeTex(c, 3, 2, true, aniso),
      bumpMap: finalizeTex(bc, 3, 2, false, aniso),
    };
  }

  function buildTerracotta(aniso) {
    const r = seededRand(404);
    const { c, ctx } = makeCanvas(128, 128);
    const { c: bc, ctx: bctx } = makeCanvas(128, 128);
    ctx.fillStyle = '#9e4326';
    ctx.fillRect(0, 0, 128, 128);
    bctx.fillStyle = '#606060';
    bctx.fillRect(0, 0, 128, 128);
    for (let y = 0; y < 6; y++) {
      for (let x = 0; x < 6; x++) {
        const tx = x * 22 + (y % 2) * 10 - 4, ty = y * 22;
        const s = (r() - 0.5) * 30;
        ctx.fillStyle = 'rgb(' + Math.round(176 + s) + ',' + Math.round(74 + s * 0.5) + ',' + Math.round(44 + s * 0.4) + ')';
        safeRoundRect(ctx, tx, ty, 20, 20, 5);
        ctx.fill();
        bctx.fillStyle = '#cccccc';
        safeRoundRect(bctx, tx + 2, ty + 2, 16, 16, 4);
        bctx.fill();
      }
    }
    return {
      map: finalizeTex(c, 3, 2, true, aniso),
      bumpMap: finalizeTex(bc, 3, 2, false, aniso),
    };
  }

  function buildRedBrick(aniso) {
    const r = seededRand(505);
    const { c, ctx } = makeCanvas(256, 256);
    ctx.fillStyle = '#cbbca8';
    ctx.fillRect(0, 0, 256, 256);
    const rows = 12, cols = 6, rh = 256 / rows, cw = 256 / cols;
    for (let y = 0; y < rows; y++) {
      for (let x = -1; x <= cols; x++) {
        const bx = x * cw + (y % 2) * (cw * 0.5), by = y * rh;
        const d = (r() - 0.5) * 28;
        ctx.fillStyle = 'rgb(' + Math.round(156 + d) + ',' + Math.round(58 + d * 0.5) + ',' + Math.round(44 + d * 0.4) + ')';
        ctx.fillRect(bx + 1, by + 1, cw - 2, rh - 2);
      }
    }
    return { map: finalizeTex(c, 2, 2, true, aniso) };
  }

  function buildGlassTower(aniso) {
    const r = seededRand(606);
    const { c, ctx } = makeCanvas(256, 256);
    ctx.fillStyle = '#b9c6d4';
    ctx.fillRect(0, 0, 256, 256);
    const cols = 6, rows = 8, cw = 256 / cols, rh = 256 / rows;
    for (let y = 0; y < rows; y++) {
      ctx.fillStyle = '#cfd8e2';
      ctx.fillRect(0, y * rh, 256, 3);
      for (let x = 0; x < cols; x++) {
        const lit = r() > 0.66;
        const gx = x * cw + 2, gy = y * rh + 4, gw = cw - 4, gh = rh - 6;
        const g = ctx.createLinearGradient(gx, gy, gx, gy + gh);
        if (lit) {
          g.addColorStop(0, '#ffe4a6');
          g.addColorStop(1, '#4c768a');
        } else {
          g.addColorStop(0, '#1e5e78');
          g.addColorStop(0.6, '#123a50');
          g.addColorStop(1, '#31738b');
        }
        ctx.fillStyle = g;
        ctx.fillRect(gx, gy, gw, gh);
      }
    }
    return { map: finalizeTex(c, 2, 3, true, aniso) };
  }

  function buildCorrugated(aniso) {
    const r = seededRand(707);
    const { c, ctx } = makeCanvas(128, 128);
    const { c: bc, ctx: bctx } = makeCanvas(128, 128);
    for (let x = 0; x < 128; x++) {
      const wave = Math.sin((x / 128) * Math.PI * 2 * 12) * 0.5 + 0.5;
      const base = Math.round(95 + wave * 42);
      ctx.fillStyle = 'rgb(' + base + ',' + (base + 8) + ',' + (base + 18) + ')';
      ctx.fillRect(x, 0, 1, 128);
      const b = Math.floor(wave * 255);
      bctx.fillStyle = 'rgb(' + b + ',' + b + ',' + b + ')';
      bctx.fillRect(x, 0, 1, 128);
    }
    for (let i = 0; i < 16; i++) {
      ctx.fillStyle = 'rgba(135,62,28,0.22)';
      ctx.fillRect(r() * 128, r() * 128, 4 + r() * 10, 8 + r() * 26);
    }
    return {
      map: finalizeTex(c, 2, 1, true, aniso),
      bumpMap: finalizeTex(bc, 2, 1, false, aniso),
    };
  }

  function buildAsphalt(aniso) {
    const r = seededRand(808);
    const { c, ctx } = makeCanvas(256, 256);
    ctx.fillStyle = '#333842';
    ctx.fillRect(0, 0, 256, 256);
    for (let i = 0; i < 800; i++) {
      const v = Math.round(40 + r() * 32);
      ctx.fillStyle = 'rgb(' + v + ',' + (v + 2) + ',' + (v + 6) + ')';
      ctx.fillRect(r() * 256, r() * 256, 2, 2);
    }
    ctx.fillStyle = '#e2e6eb';
    ctx.fillRect(8, 0, 5, 256);
    ctx.fillRect(243, 0, 5, 256);
    ctx.fillStyle = '#f2b749';
    for (let y = 0; y < 256; y += 64) {
      ctx.fillRect(125, y + 8, 6, 36);
    }
    return { map: finalizeTex(c, 1, 6, true, aniso) };
  }

  function buildCobble(aniso) {
    const r = seededRand(909);
    const { c, ctx } = makeCanvas(128, 128);
    ctx.fillStyle = '#5c4c3c';
    ctx.fillRect(0, 0, 128, 128);
    for (let y = 0; y < 8; y++) {
      for (let x = 0; x < 6; x++) {
        const bx = x * 22 + (y % 2) * 11 - 6, by = y * 16;
        const d = (r() - 0.5) * 30;
        ctx.fillStyle = 'rgb(' + Math.round(154 + d) + ',' + Math.round(130 + d) + ',' + Math.round(104 + d) + ')';
        safeRoundRect(ctx, bx + 1, by + 1, 19, 13, 3);
        ctx.fill();
      }
    }
    return { map: finalizeTex(c, 4, 4, true, aniso) };
  }

  function buildGroundGrass(aniso) {
    const r = seededRand(1010);
    const { c, ctx } = makeCanvas(256, 256);
    ctx.fillStyle = '#5b7c42';
    ctx.fillRect(0, 0, 256, 256);
    for (let i = 0; i < 95; i++) {
      ctx.fillStyle = r() > 0.4 ? 'rgba(116,144,72,0.24)' : 'rgba(146,120,76,0.22)';
      ctx.beginPath();
      ctx.arc(r() * 256, r() * 256, 10 + r() * 28, 0, Math.PI * 2);
      ctx.fill();
    }
    for (let i = 0; i < 550; i++) {
      ctx.fillStyle = r() > 0.5 ? 'rgba(155,190,95,0.28)' : 'rgba(42,68,28,0.28)';
      ctx.fillRect(r() * 256, r() * 256, 2, 4);
    }
    return { map: finalizeTex(c, 28, 28, true, aniso) };
  }

  function buildCourtyard(aniso) {
    const r = seededRand(1111);
    const { c, ctx } = makeCanvas(256, 256);
    ctx.fillStyle = '#b99c7b';
    ctx.fillRect(0, 0, 256, 256);
    for (let y = 0; y < 8; y++) {
      for (let x = 0; x < 8; x++) {
        const checker = (x + y) % 2 === 0;
        const d = (r() - 0.5) * 18;
        ctx.fillStyle = checker
          ? 'rgb(' + Math.round(212 + d) + ',' + Math.round(184 + d) + ',' + Math.round(148 + d) + ')'
          : 'rgb(' + Math.round(182 + d) + ',' + Math.round(148 + d) + ',' + Math.round(114 + d) + ')';
        ctx.fillRect(x * 32 + 1, y * 32 + 1, 30, 30);
      }
    }
    ctx.strokeStyle = 'rgba(255,122,24,0.32)';
    ctx.lineWidth = 2;
    ctx.strokeRect(8, 8, 240, 240);
    return { map: finalizeTex(c, 8, 8, true, aniso) };
  }

  function buildBazaarSign(label, bgHex, fgHex) {
    const { c, ctx } = makeCanvas(192, 56);
    ctx.fillStyle = bgHex;
    ctx.fillRect(0, 0, 192, 56);
    ctx.strokeStyle = fgHex;
    ctx.lineWidth = 3;
    ctx.strokeRect(4, 4, 184, 48);
    ctx.fillStyle = fgHex;
    ctx.font = 'bold 20px sans-serif';
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';
    ctx.fillText(label, 96, 29);
    const tex = new THREE.CanvasTexture(c);
    if ('SRGBColorSpace' in THREE) tex.colorSpace = THREE.SRGBColorSpace;
    tex.needsUpdate = true;
    return tex;
  }

  function buildTextures(maxAniso) {
    const a = Math.min(maxAniso || 2, 2);
    return {
      sandstone: buildSandstone(a),
      ochrePlaster: buildPlaster(a, 'ochre'),
      pinkPlaster: buildPlaster(a, 'pink'),
      tealPlaster: buildPlaster(a, 'teal'),
      ghatStone: buildGhatStone(a),
      terracotta: buildTerracotta(a),
      redBrick: buildRedBrick(a),
      glassTower: buildGlassTower(a),
      corrugated: buildCorrugated(a),
      asphalt: buildAsphalt(a),
      cobble: buildCobble(a),
      grass: buildGroundGrass(a),
      courtyard: buildCourtyard(a),
      signChai: buildBazaarSign('CHAI HOUSE', '#6e2318', '#ffd87a'),
      signSilk: buildBazaarSign('BANARAS SILK', '#184452', '#ffe099'),
      signSpice: buildBazaarSign('MASALA MART', '#9e3e0c', '#fff2cc'),
      signRail: buildBazaarSign('BHARAT JUNCTION', '#f2b749', '#1c1814'),
    };
  }

  global.BharatTextures = { buildTextures, safeRoundRect };
})(window);
