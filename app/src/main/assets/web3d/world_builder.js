/* world_builder.js — Bharat Battle Royale v3.0
 * Rich Procedural Indian-Inspired 3D Open World (7 Districts + Playable Training Arena)
 * Fixes BANARAS & METRO spawn-inside-collider bugs, adds Training swimming pool,
 * replaces plain boxes with multi-part architectural silhouettes (verandas, windows,
 * shutters, pitched roofs, setbacks, sleepers, bogies, signboards, gantry crane,
 * layered organic tree canopies, marigold garlands), and provides buildFallbackWorld().
 */
(function (global) {
  'use strict';

  const DISTRICT_COORDS = {
    TRAINING:   { x: 0,   z: 0,   spawnX: 0,   spawnZ: 20,  yaw: 0,    r: 30, name: 'Training Arena' },
    BANARAS:    { x: -65, z: 20,  spawnX: -66, spawnZ: 34,  yaw: -70,  r: 34, name: 'Banaras Riverfront' },
    METRO:      { x: 68,  z: 8,   spawnX: 48,  spawnZ: 10,  yaw: -90,  r: 34, name: 'Modern Tech City' },
    VILLAGE:    { x: -62, z: -60, spawnX: -50, spawnZ: -46, yaw: 45,   r: 30, name: 'Traditional Gaon' },
    RAILWAY:    { x: 62,  z: -60, spawnX: 48,  spawnZ: -44, yaw: -115, r: 32, name: 'Junction Railway' },
    INDUSTRIAL: { x: 0,   z: -78, spawnX: 0,   spawnZ: -56, yaw: 180,  r: 30, name: 'Industrial Depot' },
    FOREST:     { x: 0,   z: 78,  spawnX: -4,  spawnZ: 56,  yaw: 0,    r: 34, name: 'Aravalli Hills' },
    MARKET:     { x: 40,  z: 58,  spawnX: 30,  spawnZ: 46,  yaw: 155,  r: 26, name: 'Heritage Bazaar' },
  };

  const TRAINING_CHECKPOINTS = [
    { idx: 0, x: 0,   y: 1.4, z: 10,  hint: 'Sprint Track — Hold Shift through the saffron arches' },
    { idx: 1, x: 0,   y: 1.4, z: 0,   hint: 'Vault Hurdles — Tap E or Space near low barriers' },
    { idx: 2, x: 0,   y: 1.4, z: -10, hint: 'Slide Gate — Sprint into C to slide beneath beam' },
    { idx: 3, x: 11,  y: 2.3, z: -11, hint: 'Jump Pads — Chain precision jumps upward' },
    { idx: 4, x: 16,  y: 5.0, z: 0,   hint: 'Climb Tower — Scale ledges to the lookout deck' },
    { idx: 5, x: 9,   y: 1.4, z: 11,  hint: 'Finish Arch — Cross to lock your personal best!' },
  ];

  function buildWorld(scene, tex, qualityLevel) {
    const colliders = [];
    const vaults = [];
    const climbs = [];
    const waterZones = [];
    const checkpointMeshes = [];
    const boats = [];
    const diyas = [];
    const clouds = [];
    const flags = [];
    let assetCount = 0;

    const track = (m) => { assetCount++; return m; };
    const addShadow = (m, cast = true, recv = true) => {
      m.castShadow = cast && qualityLevel >= 1;
      m.receiveShadow = recv;
      return track(m);
    };

    const addBoxCollider = (x, y, z, w, h, d, tag = 'solid') => {
      colliders.push({
        minX: x - w / 2, maxX: x + w / 2,
        minY: y - h / 2, maxY: y + h / 2,
        minZ: z - d / 2, maxZ: z + d / 2,
        tag,
      });
    };

    // Shared PBR Materials
    const M = {
      sandstone:  new THREE.MeshStandardMaterial({ map: tex.sandstone.map, bumpMap: tex.sandstone.bumpMap, bumpScale: 0.08, roughness: 0.78 }),
      ochre:      new THREE.MeshStandardMaterial({ map: tex.ochrePlaster.map, roughness: 0.85 }),
      pink:       new THREE.MeshStandardMaterial({ map: tex.pinkPlaster ? tex.pinkPlaster.map : tex.ochrePlaster.map, roughness: 0.84 }),
      tealWall:   new THREE.MeshStandardMaterial({ map: tex.tealPlaster ? tex.tealPlaster.map : tex.ochrePlaster.map, roughness: 0.84 }),
      ghat:       new THREE.MeshStandardMaterial({ map: tex.ghatStone.map, bumpMap: tex.ghatStone.bumpMap, bumpScale: 0.09, roughness: 0.45 }),
      terracotta: new THREE.MeshStandardMaterial({ map: tex.terracotta.map, bumpMap: tex.terracotta.bumpMap, bumpScale: 0.1, roughness: 0.76 }),
      brick:      new THREE.MeshStandardMaterial({ map: tex.redBrick.map, roughness: 0.82 }),
      glass:      new THREE.MeshStandardMaterial({ map: tex.glassTower.map, roughness: 0.16, metalness: 0.65 }),
      corrugated: new THREE.MeshStandardMaterial({ map: tex.corrugated.map, bumpMap: tex.corrugated.bumpMap, bumpScale: 0.08, roughness: 0.46, metalness: 0.62 }),
      asphalt:    new THREE.MeshStandardMaterial({ map: tex.asphalt.map, roughness: 0.88 }),
      cobble:     new THREE.MeshStandardMaterial({ map: tex.cobble.map, roughness: 0.86 }),
      grass:      new THREE.MeshStandardMaterial({ map: tex.grass.map, roughness: 0.94 }),
      courtyard:  new THREE.MeshStandardMaterial({ map: tex.courtyard.map, roughness: 0.74 }),
      concrete:   new THREE.MeshStandardMaterial({ color: 0xc2c8d1, roughness: 0.76 }),
      curb:       new THREE.MeshStandardMaterial({ color: 0x9aa2ad, roughness: 0.80 }),
      darkSteel:  new THREE.MeshStandardMaterial({ color: 0x353c48, roughness: 0.42, metalness: 0.78 }),
      gold:       new THREE.MeshStandardMaterial({ color: 0xffc247, roughness: 0.25, metalness: 0.85, emissive: 0x442800, emissiveIntensity: 0.2 }),
      saffron:    new THREE.MeshStandardMaterial({ color: 0xff7a18, roughness: 0.55, emissive: 0x3a1400, emissiveIntensity: 0.22 }),
      flagMat:    new THREE.MeshStandardMaterial({ color: 0xff7a18, roughness: 0.55, side: THREE.DoubleSide, emissive: 0x4a1800, emissiveIntensity: 0.25 }),
      teal:       new THREE.MeshStandardMaterial({ color: 0x00d1b2, roughness: 0.35, metalness: 0.25, emissive: 0x00332b, emissiveIntensity: 0.35 }),
      crimson:    new THREE.MeshStandardMaterial({ color: 0xb82948, roughness: 0.72 }),
      yellow:     new THREE.MeshStandardMaterial({ color: 0xf2b749, roughness: 0.48, metalness: 0.28 }),
      wood:       new THREE.MeshStandardMaterial({ color: 0x6b4426, roughness: 0.86 }),
      darkWin:    new THREE.MeshStandardMaterial({ color: 0x1e2c3d, roughness: 0.22, metalness: 0.5 }),
      litWin:     new THREE.MeshStandardMaterial({ color: 0xffdf99, emissive: 0xffb347, emissiveIntensity: 0.35, roughness: 0.3 }),
      mudWall:    new THREE.MeshStandardMaterial({ color: 0xd4b28a, roughness: 0.92 }),
      tankBlue:   new THREE.MeshStandardMaterial({ color: 0x1c6fa8, roughness: 0.48 }),
      foliage:    new THREE.MeshStandardMaterial({ color: 0x3d7335, roughness: 0.88 }),
      foliageMid: new THREE.MeshStandardMaterial({ color: 0x4f8a3c, roughness: 0.86 }),
      foliageDk:  new THREE.MeshStandardMaterial({ color: 0x28542a, roughness: 0.90 }),
      rock:       new THREE.MeshStandardMaterial({ color: 0x736c62, roughness: 0.92 }),
      hay:        new THREE.MeshStandardMaterial({ color: 0xc9ab56, roughness: 0.96 }),
      lampGlow:   new THREE.MeshBasicMaterial({ color: 0xffe4a0 }),
      diyaGlow:   new THREE.MeshBasicMaterial({ color: 0xffae33 }),
      white:      new THREE.MeshStandardMaterial({ color: 0xf1ece3, roughness: 0.72 }),
      waterPool:  new THREE.MeshStandardMaterial({ color: 0x0aa7be, roughness: 0.14, metalness: 0.32, transparent: true, opacity: 0.84 }),
    };

    // ------------------------------------------------------------------
    // TERRAIN GROUND & SIDEWALK-CURBED CONNECTING ROADS
    // ------------------------------------------------------------------
    const ground = new THREE.Mesh(new THREE.PlaneGeometry(360, 360), M.grass);
    ground.rotation.x = -Math.PI / 2;
    ground.receiveShadow = true;
    scene.add(track(ground));

    function addRoadStrip(x1, z1, x2, z2, width, mat, withSidewalks) {
      const dx = x2 - x1, dz = z2 - z1;
      const len = Math.hypot(dx, dz);
      const angle = -Math.atan2(dx, dz);
      const mesh = new THREE.Mesh(new THREE.PlaneGeometry(width, len), mat);
      mesh.rotation.x = -Math.PI / 2;
      mesh.rotation.z = angle;
      mesh.position.set((x1 + x2) / 2, 0.04, (z1 + z2) / 2);
      mesh.receiveShadow = true;
      scene.add(track(mesh));
      if (withSidewalks) {
        const sw = new THREE.Mesh(new THREE.BoxGeometry(width + 2.2, 0.08, len), M.curb);
        sw.rotation.y = angle;
        sw.position.set((x1 + x2) / 2, 0.0, (z1 + z2) / 2);
        sw.receiveShadow = true;
        scene.add(track(sw));
      }
    }

    addRoadStrip(0, 20, -60, 34, 6.4, M.cobble, true);
    addRoadStrip(0, 0, 50, 10, 7.8, M.asphalt, true);
    addRoadStrip(-52, 22, -52, -46, 5.2, M.cobble, false);
    addRoadStrip(-50, -56, 0, -58, 6.0, M.asphalt, false);
    addRoadStrip(0, -58, 52, -52, 6.4, M.asphalt, false);
    addRoadStrip(62, -48, 64, 8, 7.2, M.asphalt, true);
    addRoadStrip(40, 54, 58, 22, 5.6, M.cobble, true);
    addRoadStrip(0, 28, 32, 48, 5.4, M.cobble, false);
    addRoadStrip(0, 26, -4, 58, 4.8, M.cobble, false);

    // Streetlight arms & glowing lanterns (curved mast silhouette)
    const lampPositions = [];
    for (const [x1, z1, x2, z2] of [[0,20,-60,34],[0,0,50,10],[62,-48,64,8],[0,28,32,48],[40,54,58,22]]) {
      for (let i = 1; i < 4; i++) {
        const t = i / 4;
        lampPositions.push([x1 + (x2 - x1) * t + 4.1, z1 + (z2 - z1) * t]);
      }
    }
    const poleGeo = new THREE.CylinderGeometry(0.07, 0.12, 5.4, 7);
    const armGeo = new THREE.BoxGeometry(1.1, 0.12, 0.12);
    const bulbGeo = new THREE.SphereGeometry(0.24, 8, 8);
    const poles = new THREE.InstancedMesh(poleGeo, M.darkSteel, lampPositions.length);
    const arms = new THREE.InstancedMesh(armGeo, M.darkSteel, lampPositions.length);
    const bulbs = new THREE.InstancedMesh(bulbGeo, M.lampGlow, lampPositions.length);
    const dummy = new THREE.Object3D();
    lampPositions.forEach(([lx, lz], i) => {
      dummy.position.set(lx, 2.7, lz); dummy.rotation.set(0, 0, 0); dummy.scale.set(1, 1, 1); dummy.updateMatrix();
      poles.setMatrixAt(i, dummy.matrix);
      dummy.position.set(lx - 0.5, 5.35, lz); dummy.updateMatrix();
      arms.setMatrixAt(i, dummy.matrix);
      dummy.position.set(lx - 0.95, 5.15, lz); dummy.updateMatrix();
      bulbs.setMatrixAt(i, dummy.matrix);
    });
    scene.add(track(poles), track(arms), track(bulbs));

    // Shared window strip helper for facades
    function addFacadeWindows(parent, w, h, d, rows, cols, zSign, useLit) {
      for (let r = 0; r < rows; r++) {
        const wy = 2.0 + r * ((h - 2.6) / Math.max(1, rows));
        for (let c = 0; c < cols; c++) {
          const wx = -w * 0.34 + (cols === 1 ? 0 : (c / (cols - 1)) * w * 0.68);
          const frame = new THREE.Mesh(new THREE.BoxGeometry(1.18, 1.48, 0.18), M.sandstone);
          frame.position.set(wx, wy, zSign * (d / 2 + 0.04));
          const pane = new THREE.Mesh(
            new THREE.BoxGeometry(0.84, 1.16, 0.22),
            (useLit && (r + c) % 2 === 0) ? M.litWin : M.darkWin
          );
          pane.position.set(wx, wy, zSign * (d / 2 + 0.06));
          const sill = new THREE.Mesh(new THREE.BoxGeometry(1.36, 0.14, 0.34), M.white);
          sill.position.set(wx, wy - 0.78, zSign * (d / 2 + 0.12));
          parent.add(frame, pane, sill);
        }
      }
    }

    // Reusable Detailed Architectural Prefabs
    function addTempleShikhara(x, z, scale = 1) {
      const g = new THREE.Group();
      g.position.set(x, 0, z);
      g.scale.setScalar(scale);

      const plinth = addShadow(new THREE.Mesh(new THREE.BoxGeometry(10.6, 1.5, 10.6), M.ghat));
      plinth.position.y = 0.75;
      const sanctum = addShadow(new THREE.Mesh(new THREE.BoxGeometry(7.2, 5.4, 7.2), M.sandstone));
      sanctum.position.y = 4.2;
      const cornice = addShadow(new THREE.Mesh(new THREE.BoxGeometry(8.3, 0.55, 8.3), M.saffron));
      cornice.position.y = 7.0;
      g.add(plinth, sanctum, cornice);

      // Corner miniature urushringa turrets
      for (const sx of [-2.8, 2.8]) {
        for (const sz of [-2.8, 2.8]) {
          const turret = addShadow(new THREE.Mesh(new THREE.ConeGeometry(0.75, 2.9, 6), M.ochre));
          turret.position.set(sx, 8.6, sz);
          const cap = new THREE.Mesh(new THREE.SphereGeometry(0.24, 8, 8), M.gold);
          cap.position.set(sx, 10.1, sz);
          g.add(turret, cap);
        }
      }

      // Multi-tier tapering shikhara spire
      for (let i = 0; i < 6; i++) {
        const w = 6.2 - i * 0.85;
        const tier = addShadow(new THREE.Mesh(new THREE.BoxGeometry(w, 1.45, w), i % 2 === 0 ? M.sandstone : M.ochre));
        tier.position.y = 7.9 + i * 1.35;
        g.add(tier);
      }
      const amalaka = addShadow(new THREE.Mesh(new THREE.CylinderGeometry(1.15, 1.45, 0.72, 16), M.saffron));
      amalaka.position.y = 16.0;
      const kalasha = addShadow(new THREE.Mesh(new THREE.ConeGeometry(0.48, 2.3, 12), M.gold));
      kalasha.position.y = 17.55;
      const flagPole = new THREE.Mesh(new THREE.CylinderGeometry(0.05, 0.05, 3.2, 6), M.gold);
      flagPole.position.set(0, 19.2, 0);
      const flag = new THREE.Mesh(new THREE.PlaneGeometry(2.0, 1.1), M.flagMat);
      flag.position.set(1.0, 20.1, 0);
      flags.push({ mesh: flag, phase: x * 0.2 });
      g.add(amalaka, kalasha, flagPole, flag);

      // Pillared Mandapa entrance porch + carved arch steps
      const porch = addShadow(new THREE.Mesh(new THREE.BoxGeometry(4.2, 0.5, 3.2), M.sandstone));
      porch.position.set(0, 5.2, 4.9);
      const porchDome = addShadow(new THREE.Mesh(new THREE.SphereGeometry(1.6, 12, 8, 0, Math.PI * 2, 0, Math.PI / 2), M.ochre));
      porchDome.position.set(0, 5.4, 4.9);
      for (const px of [-1.5, 1.5]) {
        const col = addShadow(new THREE.Mesh(new THREE.CylinderGeometry(0.22, 0.28, 3.8, 8), M.sandstone));
        col.position.set(px, 3.3, 6.0);
        g.add(col);
      }
      const door = new THREE.Mesh(new THREE.BoxGeometry(1.85, 2.8, 0.4), M.wood);
      door.position.set(0, 2.8, 3.62);
      g.add(porch, porchDome, door);

      scene.add(track(g));
      addBoxCollider(x, 6 * scale, z, 9.8 * scale, 12 * scale, 9.8 * scale, 'temple');
    }

    function addHaveli(x, z, w, h, d, bodyMat, awningMat, withInterior, signTex) {
      const g = new THREE.Group();
      g.position.set(x, 0, z);

      const plinth = addShadow(new THREE.Mesh(new THREE.BoxGeometry(w + 0.9, 0.65, d + 0.9), M.ghat));
      plinth.position.y = 0.32;
      g.add(plinth);

      if (withInterior) {
        const t = 0.38;
        const back = addShadow(new THREE.Mesh(new THREE.BoxGeometry(w, h, t), bodyMat));
        back.position.set(0, h / 2 + 0.35, -d / 2);
        const left = addShadow(new THREE.Mesh(new THREE.BoxGeometry(t, h, d), bodyMat));
        left.position.set(-w / 2, h / 2 + 0.35, 0);
        const right = addShadow(new THREE.Mesh(new THREE.BoxGeometry(t, h, d), bodyMat));
        right.position.set(w / 2, h / 2 + 0.35, 0);
        const upperFront = addShadow(new THREE.Mesh(new THREE.BoxGeometry(w, h - 3.6, t), bodyMat));
        upperFront.position.set(0, 3.6 + (h - 3.6) / 2 + 0.35, d / 2);
        const roof = addShadow(new THREE.Mesh(new THREE.BoxGeometry(w + 0.8, 0.55, d + 0.8), M.sandstone));
        roof.position.y = h + 0.55;
        const floor = new THREE.Mesh(new THREE.PlaneGeometry(w, d), M.courtyard);
        floor.rotation.x = -Math.PI / 2;
        floor.position.y = 0.67;
        g.add(back, left, right, upperFront, roof, floor);

        // Furnished Indian shop/home interior
        const counter = addShadow(new THREE.Mesh(new THREE.BoxGeometry(w * 0.55, 0.95, 0.85), M.wood));
        counter.position.set(-0.5, 1.15, -d / 2 + 1.8);
        const shelf = addShadow(new THREE.Mesh(new THREE.BoxGeometry(2.6, 2.4, 0.45), M.wood));
        shelf.position.set(w / 2 - 1.5, 1.85, -d / 2 + 0.5);
        const lamp = new THREE.Mesh(new THREE.SphereGeometry(0.24, 10, 8), M.diyaGlow);
        lamp.position.set(0, 3.1, 0);
        g.add(counter, shelf, lamp);

        addBoxCollider(x, h / 2, z - d / 2, w, h, t);
        addBoxCollider(x - w / 2, h / 2, z, t, h, d);
        addBoxCollider(x + w / 2, h / 2, z, t, h, d);
      } else {
        const body = addShadow(new THREE.Mesh(new THREE.BoxGeometry(w, h, d), bodyMat));
        body.position.y = h / 2 + 0.35;
        g.add(body);
        addFacadeWindows(g, w, h, d, Math.max(2, Math.floor(h / 4)), Math.max(2, Math.floor(w / 3.4)), 1, true);
        addFacadeWindows(g, w, h, d, Math.max(1, Math.floor(h / 4.2)), 2, -1, false);
        // Arched wooden ground door
        const door = new THREE.Mesh(new THREE.BoxGeometry(1.7, 2.6, 0.25), M.wood);
        door.position.set(-w * 0.22, 1.65, d / 2 + 0.08);
        g.add(door);
        addBoxCollider(x, h / 2, z, w, h, d);
      }

      // Cornice band + scalloped parapet + blue Indian water tank + AC unit
      const cornice = addShadow(new THREE.Mesh(new THREE.BoxGeometry(w + 1.0, 0.48, d + 1.0), M.sandstone));
      cornice.position.y = h + 0.4;
      for (const [px, pz, pw, pd] of [[0, d / 2, w + 0.5, 0.3], [0, -d / 2, w + 0.5, 0.3]]) {
        const par = addShadow(new THREE.Mesh(new THREE.BoxGeometry(pw, 0.85, pd), bodyMat));
        par.position.set(px, h + 1.05, pz);
        g.add(par);
      }
      const tank = addShadow(new THREE.Mesh(new THREE.CylinderGeometry(0.68, 0.72, 1.28, 12), M.tankBlue));
      tank.position.set(-w * 0.28, h + 1.28, -d * 0.2);
      const ac = addShadow(new THREE.Mesh(new THREE.BoxGeometry(0.85, 0.65, 0.55), M.concrete));
      ac.position.set(w / 2 + 0.28, h * 0.58, d * 0.2);
      g.add(cornice, tank, ac);

      // Jharokha cantilevered balcony with slim colonnettes & dome
      const balBase = addShadow(new THREE.Mesh(new THREE.BoxGeometry(3.0, 0.35, 1.5), M.sandstone));
      balBase.position.set(0, h * 0.55, d / 2 + 0.75);
      for (const cx of [-1.2, 1.2]) {
        const col = new THREE.Mesh(new THREE.CylinderGeometry(0.11, 0.14, 2.0, 8), M.sandstone);
        col.position.set(cx, h * 0.55 + 1.15, d / 2 + 1.3);
        g.add(col);
      }
      const miniDome = addShadow(new THREE.Mesh(new THREE.SphereGeometry(1.15, 12, 8, 0, Math.PI * 2, 0, Math.PI / 2), M.saffron));
      miniDome.scale.set(1.35, 0.72, 0.82);
      miniDome.position.set(0, h * 0.55 + 2.1, d / 2 + 0.85);
      const awning = addShadow(new THREE.Mesh(new THREE.BoxGeometry(w * 0.88, 0.14, 2.2), awningMat));
      awning.position.set(0, 3.25, d / 2 + 1.0);
      awning.rotation.x = 0.28;
      g.add(balBase, miniDome, awning);

      if (signTex) {
        const sign = new THREE.Mesh(
          new THREE.PlaneGeometry(3.6, 1.1),
          new THREE.MeshBasicMaterial({ map: signTex })
        );
        sign.position.set(0, 3.95, d / 2 + 0.26);
        g.add(sign);
      }

      scene.add(track(g));
    }

    function addChhatriPavilion(x, y, z, scale = 1) {
      const g = new THREE.Group();
      g.position.set(x, y, z);
      g.scale.setScalar(scale);
      const base = addShadow(new THREE.Mesh(new THREE.CylinderGeometry(2.8, 3.1, 0.5, 8), M.ghat));
      base.position.y = 0.25;
      g.add(base);
      for (let i = 0; i < 6; i++) {
        const a = (i / 6) * Math.PI * 2;
        const p = addShadow(new THREE.Mesh(new THREE.CylinderGeometry(0.18, 0.23, 3.6, 8), M.sandstone));
        p.position.set(Math.cos(a) * 2.1, 2.1, Math.sin(a) * 2.1);
        g.add(p);
      }
      const rim = addShadow(new THREE.Mesh(new THREE.CylinderGeometry(2.95, 2.7, 0.35, 10), M.sandstone));
      rim.position.y = 4.0;
      const dome = addShadow(new THREE.Mesh(new THREE.SphereGeometry(2.15, 16, 12, 0, Math.PI * 2, 0, Math.PI / 2), M.sandstone));
      dome.position.y = 4.1;
      const finial = new THREE.Mesh(new THREE.ConeGeometry(0.22, 0.9, 8), M.gold);
      finial.position.y = 6.55;
      g.add(rim, dome, finial);
      scene.add(track(g));
      return g;
    }

    // ------------------------------------------------------------------
    // 0. PLAYABLE TRAINING ARENA (0, 0) + SWIMMING POOL!
    // ------------------------------------------------------------------
    const courtFloor = new THREE.Mesh(new THREE.BoxGeometry(58, 0.2, 58), M.courtyard);
    courtFloor.position.set(0, -0.05, 0);
    courtFloor.receiveShadow = true;
    scene.add(track(courtFloor));

    for (const [wx, wz, ww, wd] of [[0, 29, 58, 1.2], [0, -29, 58, 1.2], [29, 0, 1.2, 58], [-29, 0, 1.2, 58]]) {
      const wall = addShadow(new THREE.Mesh(new THREE.BoxGeometry(ww, 2.4, wd), M.sandstone));
      wall.position.set(wx, 1.2, wz);
      scene.add(wall);
    }
    addChhatriPavilion(-27, 0, 27, 0.9);
    addChhatriPavilion(27, 0, 27, 0.9);
    addChhatriPavilion(-27, 0, -27, 0.9);
    addChhatriPavilion(27, 0, -27, 0.9);

    // Training Swimming Pool (west side of arena: x = -22..-10, z = -10..10)
    const poolRim = addShadow(new THREE.Mesh(new THREE.BoxGeometry(13.2, 0.35, 21.2), M.white));
    poolRim.position.set(-16, 0.14, 0);
    const poolWater = new THREE.Mesh(new THREE.PlaneGeometry(11.6, 19.6), M.waterPool);
    poolWater.rotation.x = -Math.PI / 2;
    poolWater.position.set(-16, 0.34, 0);
    scene.add(poolRim, track(poolWater));
    for (let l = -1; l <= 1; l++) {
      const lane = new THREE.Mesh(new THREE.BoxGeometry(0.12, 0.08, 18.8), M.saffron);
      lane.position.set(-16 + l * 3.0, 0.35, 0);
      scene.add(lane);
    }
    waterZones.push({ minX: -21.8, maxX: -10.2, minZ: -9.8, maxZ: 9.8, surfaceY: 0.34 });

    // Sprint Track Arches (z = 14, 10, 6)
    for (const az of [14, 10, 6]) {
      const pL = addShadow(new THREE.Mesh(new THREE.BoxGeometry(0.65, 4.4, 0.65), M.saffron));
      pL.position.set(-2.8, 2.2, az);
      const pR = pL.clone(); pR.position.x = 2.8;
      const top = addShadow(new THREE.Mesh(new THREE.BoxGeometry(6.5, 0.55, 0.72), M.gold));
      top.position.set(0, 4.35, az);
      scene.add(pL, pR, top);
    }

    // Vault Hurdles
    for (const vz of [2.5, -0.2, -2.9]) {
      const hurdle = addShadow(new THREE.Mesh(new THREE.BoxGeometry(4.4, 1.05, 0.45), M.saffron));
      hurdle.position.set(0, 0.525, vz);
      const rail = new THREE.Mesh(new THREE.BoxGeometry(4.6, 0.14, 0.55), M.gold);
      rail.position.set(0, 1.08, vz);
      scene.add(hurdle, rail);
      vaults.push({ x: 0, z: vz, w: 4.6, d: 1.4, h: 1.1 });
    }

    // Slide Beam Passages
    for (const sz of [-7.5, -10, -12.5]) {
      const sL = addShadow(new THREE.Mesh(new THREE.BoxGeometry(0.5, 3.0, 0.5), M.sandstone));
      sL.position.set(-2.5, 1.5, sz);
      const sR = sL.clone(); sR.position.x = 2.5;
      const beam = addShadow(new THREE.Mesh(new THREE.BoxGeometry(5.5, 0.75, 0.6), M.crimson));
      beam.position.set(0, 1.65, sz);
      scene.add(sL, sR, beam);
      addBoxCollider(0, 1.65, sz, 5.4, 0.75, 0.6, 'slide_beam');
    }

    // Precision Jump Pads
    const padCoords = [
      [5.5, 0.45, -12.5, 2.8, 0.9, 2.8],
      [8.5, 0.85, -11.8, 2.8, 1.7, 2.8],
      [11.0, 1.2, -11.0, 3.2, 2.4, 3.2],
      [13.6, 1.55, -7.2, 2.8, 3.1, 2.8],
    ];
    for (const [px, py, pz, pw, ph, pd] of padCoords) {
      const pad = addShadow(new THREE.Mesh(new THREE.BoxGeometry(pw, ph, pd), M.teal));
      pad.position.set(px, ph / 2, pz);
      scene.add(pad);
      addBoxCollider(px, ph / 2, pz, pw, ph, pd, 'platform');
    }

    // Vertical Climb Tower with orange grip rungs
    const tower = addShadow(new THREE.Mesh(new THREE.BoxGeometry(4.6, 4.2, 4.6), M.sandstone));
    tower.position.set(16, 2.1, 0);
    const l1 = addShadow(new THREE.Mesh(new THREE.BoxGeometry(3.4, 0.32, 0.6), M.saffron));
    l1.position.set(16, 1.5, -2.5);
    const l2 = l1.clone(); l2.position.y = 2.9;
    const deckRail = addShadow(new THREE.Mesh(new THREE.BoxGeometry(4.6, 0.9, 0.25), M.teal));
    deckRail.position.set(16, 4.65, 2.2);
    scene.add(tower, l1, l2, deckRail);
    addBoxCollider(16, 2.1, 0, 4.6, 4.2, 4.6, 'climb_tower');
    climbs.push({ x: 16, z: 0, w: 6.2, d: 6.2, topY: 4.25 });

    // Finish Arch (9, 11)
    const fL = addShadow(new THREE.Mesh(new THREE.BoxGeometry(0.6, 4.5, 0.6), M.teal));
    fL.position.set(6.5, 2.25, 11);
    const fR = fL.clone(); fR.position.x = 11.5;
    const fT = addShadow(new THREE.Mesh(new THREE.BoxGeometry(5.6, 0.6, 0.7), M.gold));
    fT.position.set(9, 4.5, 11);
    scene.add(fL, fR, fT);

    // 6 Animated Glowing Checkpoint Rings
    for (const cp of TRAINING_CHECKPOINTS) {
      const grp = new THREE.Group();
      grp.position.set(cp.x, cp.y, cp.z);
      const ring = new THREE.Mesh(
        new THREE.TorusGeometry(1.55, 0.14, 12, 32),
        new THREE.MeshStandardMaterial({ color: cp.idx === 0 ? 0x00d1b2 : 0xff7a18, emissive: cp.idx === 0 ? 0x00a890 : 0xcc4400, emissiveIntensity: 0.7 })
      );
      ring.rotation.x = Math.PI / 2;
      const beam = new THREE.Mesh(
        new THREE.CylinderGeometry(0.35, 0.9, 8.5, 12, 1, true),
        new THREE.MeshBasicMaterial({ color: 0x00d1b2, transparent: true, opacity: 0.14, side: THREE.DoubleSide, depthWrite: false })
      );
      beam.position.y = 3.5;
      grp.add(ring, beam);
      scene.add(track(grp));
      checkpointMeshes.push({ grp, ring, beam, idx: cp.idx });
    }

    // ------------------------------------------------------------------
    // 1. BANARAS RIVERFRONT & GHATS (-65, 20)
    // ------------------------------------------------------------------
    const waterGeo = new THREE.PlaneGeometry(56, 116, 20, 20);
    const waterMat = new THREE.MeshStandardMaterial({
      color: 0x0e6e7d, roughness: 0.14, metalness: 0.55,
      transparent: true, opacity: 0.88,
    });
    const river = new THREE.Mesh(waterGeo, waterMat);
    river.rotation.x = -Math.PI / 2;
    river.position.set(-102, -0.35, 20);
    river.receiveShadow = true;
    scene.add(track(river));
    waterZones.push({ minX: -130, maxX: -74, minZ: -38, maxZ: 78, surfaceY: -0.35 });

    // Stepped sandstone ghats + brass bollard posts
    for (let s = 0; s < 7; s++) {
      const step = addShadow(new THREE.Mesh(new THREE.BoxGeometry(2.6, 0.65, 78), M.ghat));
      step.position.set(-72 + s * 2.2, -0.3 + s * 0.28, 20);
      scene.add(step);
    }
    addTempleShikhara(-52, 8, 1.08);
    addTempleShikhara(-55, 42, 0.90);
    addHaveli(-46, 22, 10, 10.5, 8, M.ochre, M.saffron, true, tex.signSilk);
    addChhatriPavilion(-62, 0.2, 24, 1.15);
    addChhatriPavilion(-62, 0.2, 2, 0.85);

    // Bobbing wooden rowboats with arched canopies
    for (let i = 0; i < 4; i++) {
      const b = new THREE.Group();
      const hull = addShadow(new THREE.Mesh(new THREE.BoxGeometry(2.2, 0.65, 5.6), M.wood));
      const prow = addShadow(new THREE.Mesh(new THREE.ConeGeometry(1.15, 1.6, 4), M.wood));
      prow.rotation.x = Math.PI / 2;
      prow.position.z = 3.5;
      const canopy = addShadow(new THREE.Mesh(new THREE.CylinderGeometry(1.12, 1.12, 2.8, 10, 1, false, 0, Math.PI), i % 2 === 0 ? M.saffron : M.crimson));
      canopy.rotation.z = Math.PI / 2;
      canopy.rotation.y = Math.PI / 2;
      canopy.position.y = 0.78;
      b.add(hull, prow, canopy);
      b.position.set(-80 - i * 4.8, -0.25, 2 + i * 13);
      scene.add(track(b));
      boats.push({ mesh: b, phase: i * 1.4 });
    }

    // Floating glowing river diyas
    for (let i = 0; i < 24; i++) {
      const d = new THREE.Mesh(new THREE.SphereGeometry(0.2, 6, 6), M.diyaGlow);
      d.position.set(-76 - Math.random() * 26, -0.16, -10 + Math.random() * 62);
      scene.add(d);
      diyas.push({ mesh: d, baseZ: d.position.z, speed: 0.4 + Math.random() * 0.5, phase: Math.random() * 6.28 });
    }

    // ------------------------------------------------------------------
    // 2. HERITAGE BAZAAR / OLD CITY (40, 58)
    // ------------------------------------------------------------------
    const bazaarFloor = new THREE.Mesh(new THREE.PlaneGeometry(48, 44), M.cobble);
    bazaarFloor.rotation.x = -Math.PI / 2;
    bazaarFloor.position.set(40, 0.03, 58);
    bazaarFloor.receiveShadow = true;
    scene.add(track(bazaarFloor));

    addHaveli(32, 68, 9.5, 11, 8, M.pink, M.crimson, true, tex.signChai);
    addHaveli(48, 68, 10, 9.8, 8, M.ochre, M.teal, false, tex.signSpice);
    addHaveli(51, 50, 8.5, 12, 8, M.sandstone, M.saffron, false, tex.signSilk);
    addHaveli(25, 54, 8.5, 9.0, 7.5, M.tealWall, M.saffron, false, null);

    // Detailed Bazaar stalls with support poles & stacked sacks
    for (let i = 0; i < 4; i++) {
      const sx = 31 + i * 5.2, sz = 58 + (i % 2) * 3;
      const counter = addShadow(new THREE.Mesh(new THREE.BoxGeometry(3.5, 0.9, 1.5), M.wood));
      counter.position.set(sx, 0.45, sz);
      const cloth = addShadow(new THREE.Mesh(new THREE.BoxGeometry(3.9, 0.14, 2.7), i % 2 === 0 ? M.saffron : M.teal));
      cloth.position.set(sx, 2.45, sz);
      cloth.rotation.x = 0.18;
      for (const px of [-1.6, 1.6]) {
        const pole = new THREE.Mesh(new THREE.CylinderGeometry(0.06, 0.06, 2.4, 6), M.wood);
        pole.position.set(sx + px, 1.2, sz - 0.9);
        scene.add(pole);
      }
      const sack = new THREE.Mesh(new THREE.SphereGeometry(0.36, 8, 6), M.hay);
      sack.scale.set(1, 0.85, 1);
      sack.position.set(sx + 0.9, 1.1, sz);
      scene.add(counter, cloth, sack);
    }

    // Overhead festive marigold bunting across bazaar lane
    for (let b = 0; b < 3; b++) {
      const bz = 52 + b * 6;
      const cord = new THREE.Mesh(new THREE.BoxGeometry(18, 0.08, 0.08), M.saffron);
      cord.position.set(39, 5.2, bz);
      scene.add(cord);
      for (let k = -4; k <= 4; k++) {
        const flag = new THREE.Mesh(new THREE.ConeGeometry(0.28, 0.55, 3), k % 2 === 0 ? M.yellow : M.crimson);
        flag.rotation.x = Math.PI;
        flag.position.set(39 + k * 1.9, 4.9, bz);
        scene.add(flag);
      }
    }

    // ------------------------------------------------------------------
    // 3. MODERN TECH CITY (68, 8)
    // ------------------------------------------------------------------
    const plaza = new THREE.Mesh(new THREE.PlaneGeometry(56, 54), M.concrete);
    plaza.rotation.x = -Math.PI / 2;
    plaza.position.set(68, 0.03, 8);
    plaza.receiveShadow = true;
    scene.add(track(plaza));

    const towers = [
      [78, 18, 12, 34, 12],
      [82, -2, 11, 26, 11],
      [62, -6, 10, 22, 10],
      [74, 32, 10, 28, 9],
      [56, 26, 9, 17, 9],
    ];
    for (const [tx, tz, tw, th, td] of towers) {
      // Podium base
      const podium = addShadow(new THREE.Mesh(new THREE.BoxGeometry(tw + 1.4, 3.2, td + 1.4), M.concrete));
      podium.position.set(tx, 1.6, tz);
      // Main curtain-wall shaft
      const shaft = addShadow(new THREE.Mesh(new THREE.BoxGeometry(tw, th - 3.2, td), M.glass));
      shaft.position.set(tx, 3.2 + (th - 3.2) / 2, tz);
      // Stepped architectural setback tier
      const upper = addShadow(new THREE.Mesh(new THREE.BoxGeometry(tw * 0.72, 4.2, td * 0.72), M.glass));
      upper.position.set(tx, th + 2.1, tz);
      const cap = addShadow(new THREE.Mesh(new THREE.BoxGeometry(tw * 0.76, 0.6, td * 0.76), M.concrete));
      cap.position.set(tx, th + 4.3, tz);
      const fin = new THREE.Mesh(new THREE.BoxGeometry(0.42, 5.2, 0.42), M.teal);
      fin.position.set(tx, th + 6.9, tz);
      scene.add(podium, shaft, upper, cap, fin);
      addBoxCollider(tx, th / 2, tz, tw + 0.8, th, td + 0.8);
    }
    const bridge = addShadow(new THREE.Mesh(new THREE.BoxGeometry(16, 2.2, 3.4), M.darkSteel));
    bridge.position.set(78, 13, 8);
    scene.add(bridge);
    // Tiered glowing plaza fountain
    const fRim = addShadow(new THREE.Mesh(new THREE.CylinderGeometry(3.8, 4.2, 0.7, 20), M.concrete));
    fRim.position.set(64, 0.35, 10);
    const fWater = new THREE.Mesh(new THREE.CylinderGeometry(3.2, 3.2, 0.5, 20), M.waterPool);
    fWater.position.set(64, 0.46, 10);
    const fSpire = new THREE.Mesh(new THREE.CylinderGeometry(0.28, 0.6, 2.2, 12), M.teal);
    fSpire.position.set(64, 1.4, 10);
    scene.add(fRim, fWater, fSpire);

    // ------------------------------------------------------------------
    // 4. TRADITIONAL VILLAGE / GAON (-62, -60)
    // ------------------------------------------------------------------
    function addVillageHut(x, z, rotY) {
      const g = new THREE.Group();
      g.position.set(x, 0, z);
      g.rotation.y = rotY;
      const plinth = addShadow(new THREE.Mesh(new THREE.BoxGeometry(8.2, 0.35, 7.6), M.ghat));
      plinth.position.y = 0.17;
      const wall = addShadow(new THREE.Mesh(new THREE.BoxGeometry(7.2, 3.6, 6.0), M.mudWall));
      wall.position.y = 2.0;
      const roof = addShadow(new THREE.Mesh(new THREE.ConeGeometry(6.2, 2.8, 4), M.terracotta));
      roof.position.y = 5.1;
      roof.rotation.y = Math.PI / 4;
      // Porch veranda pillars
      for (const px of [-2.8, 2.8]) {
        const p = new THREE.Mesh(new THREE.CylinderGeometry(0.14, 0.16, 3.2, 8), M.wood);
        p.position.set(px, 1.9, 3.65);
        g.add(p);
      }
      const door = new THREE.Mesh(new THREE.BoxGeometry(1.4, 2.2, 0.2), M.wood);
      door.position.set(0, 1.35, 3.04);
      const win = new THREE.Mesh(new THREE.BoxGeometry(1.1, 0.95, 0.2), M.darkWin);
      win.position.set(2.1, 2.2, 3.04);
      g.add(plinth, wall, roof, door, win);
      scene.add(track(g));
      addBoxCollider(x, 2, z, 7.4, 4, 6.4);
    }
    addVillageHut(-56, -56, 0.3);
    addVillageHut(-72, -52, -0.4);
    addVillageHut(-66, -72, 0.8);
    // Haystacks
    for (const [hx, hz] of [[-48, -62], [-66, -46]]) {
      const hay = addShadow(new THREE.Mesh(new THREE.ConeGeometry(1.6, 2.2, 10), M.hay));
      hay.position.set(hx, 1.1, hz);
      scene.add(hay);
    }
    // Brick courtyard well
    const well = addShadow(new THREE.Mesh(new THREE.CylinderGeometry(1.85, 2.05, 1.15, 16), M.brick));
    well.position.set(-60, 0.57, -62);
    const wRoof = addShadow(new THREE.Mesh(new THREE.ConeGeometry(2.5, 1.25, 4), M.terracotta));
    wRoof.position.set(-60, 3.45, -62);
    for (const px of [-1.6, 1.6]) {
      const post = new THREE.Mesh(new THREE.CylinderGeometry(0.1, 0.12, 2.6, 6), M.wood);
      post.position.set(-60 + px, 1.8, -62);
      scene.add(post);
    }
    scene.add(well, wRoof);
    for (let i = 0; i < 3; i++) {
      const crop = new THREE.Mesh(
        new THREE.PlaneGeometry(14, 7),
        i % 2 === 0 ? new THREE.MeshStandardMaterial({ color: 0xb99d3b, roughness: 0.96 }) : new THREE.MeshStandardMaterial({ color: 0x4f8a36, roughness: 0.95 })
      );
      crop.rotation.x = -Math.PI / 2;
      crop.position.set(-48 - i * 8, 0.05, -78 + i * 2);
      scene.add(crop);
    }

    // ------------------------------------------------------------------
    // 5. RAILWAY DISTRICT (62, -60)
    // ------------------------------------------------------------------
    const station = addShadow(new THREE.Mesh(new THREE.BoxGeometry(22, 7.6, 9), M.brick));
    station.position.set(62, 3.8, -70);
    const clockTower = addShadow(new THREE.Mesh(new THREE.BoxGeometry(4.5, 12.2, 4.5), M.brick));
    clockTower.position.set(62, 6.1, -70);
    const clockFace = new THREE.Mesh(new THREE.CircleGeometry(1.1, 16), M.white);
    clockFace.position.set(62, 10.2, -67.7);
    const canopy = addShadow(new THREE.Mesh(new THREE.BoxGeometry(30, 0.45, 8.2), M.darkSteel));
    canopy.position.set(62, 5.2, -61);
    const platform = addShadow(new THREE.Mesh(new THREE.BoxGeometry(34, 0.8, 7.2), M.concrete));
    platform.position.set(62, 0.4, -61.5);
    scene.add(station, clockTower, clockFace, canopy, platform);
    if (tex.signRail) {
      const sb = new THREE.Mesh(new THREE.PlaneGeometry(8.5, 1.8), new THREE.MeshBasicMaterial({ map: tex.signRail }));
      sb.position.set(62, 6.3, -65.35);
      scene.add(sb);
    }
    addBoxCollider(62, 3.8, -70, 22, 7.6, 9);

    // Twin steel tracks + wooden sleepers
    for (const tz of [-56, -51]) {
      const rail = new THREE.Mesh(new THREE.BoxGeometry(50, 0.22, 0.22), M.darkSteel);
      rail.position.set(62, 0.16, tz - 0.8);
      const rail2 = rail.clone(); rail2.position.z = tz + 0.8;
      scene.add(rail, rail2);
      for (let sx = 39; sx <= 85; sx += 2.2) {
        const tie = new THREE.Mesh(new THREE.BoxGeometry(0.42, 0.1, 2.3), M.wood);
        tie.position.set(sx, 0.06, tz);
        scene.add(tie);
      }
    }
    // Detailed passenger coaches with windows & wheel bogies
    for (let c = 0; c < 3; c++) {
      const cx = 49 + c * 11.4;
      const coach = addShadow(new THREE.Mesh(new THREE.BoxGeometry(10.5, 3.1, 2.8), c === 0 ? M.crimson : M.teal));
      coach.position.set(cx, 2.2, -56);
      const roof = addShadow(new THREE.Mesh(new THREE.CylinderGeometry(1.4, 1.4, 10.6, 12, 1, false, 0, Math.PI), M.concrete));
      roof.rotation.z = Math.PI / 2;
      roof.scale.set(0.35, 1, 1);
      roof.position.set(cx, 3.75, -56);
      const stripe = new THREE.Mesh(new THREE.BoxGeometry(10.56, 0.42, 2.85), M.white);
      stripe.position.set(cx, 2.35, -56);
      for (let w = -4; w <= 4; w += 2) {
        const win = new THREE.Mesh(new THREE.BoxGeometry(1.1, 0.72, 2.88), M.darkWin);
        win.position.set(cx + w, 2.9, -56);
        scene.add(win);
      }
      for (const wx of [-3.4, 3.4]) {
        const wheel = new THREE.Mesh(new THREE.CylinderGeometry(0.42, 0.42, 2.95, 10), M.darkSteel);
        wheel.rotation.x = Math.PI / 2;
        wheel.position.set(cx + wx, 0.52, -56);
        scene.add(wheel);
      }
      scene.add(coach, roof, stripe);
      vaults.push({ x: cx, z: -56, w: 10.6, d: 3.0, h: 3.7 });
      addBoxCollider(cx, 2.1, -56, 10.5, 3.4, 2.8);
    }
    const footBridge = addShadow(new THREE.Mesh(new THREE.BoxGeometry(3.4, 0.45, 18), M.darkSteel));
    footBridge.position.set(62, 5.8, -56);
    scene.add(footBridge);

    // ------------------------------------------------------------------
    // 6. INDUSTRIAL DISTRICT (0, -78)
    // ------------------------------------------------------------------
    const wh1 = addShadow(new THREE.Mesh(new THREE.BoxGeometry(20, 8.5, 12), M.corrugated));
    wh1.position.set(-10, 4.25, -82);
    const wh1Roof = addShadow(new THREE.Mesh(new THREE.BoxGeometry(20.6, 0.5, 13), M.darkSteel));
    wh1Roof.position.set(-10, 8.65, -82);
    const shutter = new THREE.Mesh(new THREE.BoxGeometry(6.2, 5.0, 0.2), M.yellow);
    shutter.position.set(-10, 2.5, -75.95);
    const wh2 = addShadow(new THREE.Mesh(new THREE.BoxGeometry(16, 7.2, 10), M.corrugated));
    wh2.position.set(16, 3.6, -84);
    scene.add(wh1, wh1Roof, shutter, wh2);
    addBoxCollider(-10, 4.25, -82, 20, 8.5, 12);
    addBoxCollider(16, 3.6, -84, 16, 7.2, 10);

    for (let s = 0; s < 3; s++) {
      const sh = 12 + s * 1.5;
      const silo = addShadow(new THREE.Mesh(new THREE.CylinderGeometry(2.8, 2.8, sh, 16), M.concrete));
      silo.position.set(4 + s * 6.5, sh / 2, -92);
      const dome = new THREE.Mesh(new THREE.SphereGeometry(2.8, 12, 8, 0, Math.PI * 2, 0, Math.PI / 2), M.darkSteel);
      dome.position.set(4 + s * 6.5, sh, -92);
      scene.add(silo, dome);
      addBoxCollider(4 + s * 6.5, 6, -92, 5.6, 12, 5.6);
    }
    // Yellow gantry crane truss over shipping containers
    const craneBeam = addShadow(new THREE.Mesh(new THREE.BoxGeometry(18, 0.9, 1.1), M.yellow));
    craneBeam.position.set(-8, 9.6, -69);
    for (const cx of [-16, 0]) {
      const leg = addShadow(new THREE.Mesh(new THREE.BoxGeometry(0.9, 9.6, 0.9), M.yellow));
      leg.position.set(cx, 4.8, -69);
      scene.add(leg);
    }
    scene.add(craneBeam);
    // Climbable shipping containers
    const cColors = [M.saffron, M.teal, M.crimson, M.tankBlue];
    for (let i = 0; i < 4; i++) {
      const box = addShadow(new THREE.Mesh(new THREE.BoxGeometry(6.2, 2.6, 2.6), cColors[i]));
      const cx = -12 + (i % 2) * 7.2, cz = -68 - Math.floor(i / 2) * 3.4;
      box.position.set(cx, 1.3, cz);
      scene.add(box);
      addBoxCollider(cx, 1.3, cz, 6.2, 2.6, 2.6);
      climbs.push({ x: cx, z: cz, w: 7.4, d: 3.8, topY: 2.65 });
    }

    // ------------------------------------------------------------------
    // 7. FOREST & HILLS (0, 78) + LAYERED ORGANIC TREES & BOULDERS
    // ------------------------------------------------------------------
    const hillSpecs = [
      [-14, 92, 18, 11],
      [14, 98, 22, 14],
      [-2, 108, 28, 18],
      [-28, 86, 16, 9],
      [26, 86, 14, 8],
    ];
    for (const [hx, hz, hr, hh] of hillSpecs) {
      const hill = addShadow(new THREE.Mesh(new THREE.SphereGeometry(hr, 18, 14), M.foliage));
      hill.scale.set(1.2, hh / hr, 1.1);
      hill.position.set(hx, -2.5, hz);
      scene.add(hill);
    }
    const wt = addShadow(new THREE.Mesh(new THREE.BoxGeometry(5.5, 9, 5.5), M.sandstone));
    wt.position.set(-2, 10, 96);
    scene.add(wt);
    addChhatriPavilion(-2, 14.5, 96, 1.0);

    // Layered organic multi-cluster trees (trunk + 2 leafy spheres for fuller silhouettes)
    const treeCount = qualityLevel === 0 ? 44 : (qualityLevel === 1 ? 76 : 112);
    const trunkGeo = new THREE.CylinderGeometry(0.26, 0.42, 4.2, 7);
    const canopyAGeo = new THREE.DodecahedronGeometry(2.35, 1);
    const canopyBGeo = new THREE.DodecahedronGeometry(1.75, 1);
    const trunks = new THREE.InstancedMesh(trunkGeo, M.wood, treeCount);
    const canopiesA = new THREE.InstancedMesh(canopyAGeo, M.foliageDk, treeCount);
    const canopiesB = new THREE.InstancedMesh(canopyBGeo, M.foliageMid, treeCount);
    trunks.castShadow = qualityLevel >= 1;
    canopiesA.castShadow = qualityLevel >= 1;

    let ti = 0;
    const placeTree = (tx, tz, sc) => {
      if (ti >= treeCount) return;
      dummy.position.set(tx, 2.0 * sc, tz); dummy.rotation.set(0, tx * 0.1, 0); dummy.scale.setScalar(sc); dummy.updateMatrix();
      trunks.setMatrixAt(ti, dummy.matrix);
      dummy.position.set(tx, 4.6 * sc, tz); dummy.scale.set(sc * 1.15, sc * 0.88, sc * 1.1); dummy.updateMatrix();
      canopiesA.setMatrixAt(ti, dummy.matrix);
      dummy.position.set(tx + 0.7 * sc, 5.7 * sc, tz - 0.5 * sc); dummy.scale.set(sc * 0.95, sc * 0.82, sc * 0.95); dummy.updateMatrix();
      canopiesB.setMatrixAt(ti, dummy.matrix);
      ti++;
    };
    for (let i = 0; i < treeCount; i++) {
      let tx, tz, sc = 0.82 + Math.random() * 0.72;
      if (i < treeCount * 0.6) {
        tx = -42 + Math.random() * 84;
        tz = 58 + Math.random() * 58;
      } else if (i < treeCount * 0.82) {
        tx = -80 + Math.random() * 44;
        tz = -82 + Math.random() * 44;
      } else {
        tx = -52 + Math.random() * 104;
        tz = -40 + Math.random() * 72;
        if (Math.hypot(tx, tz) < 34) tx += 36;
      }
      placeTree(tx, tz, sc);
    }
    scene.add(track(trunks), track(canopiesA), track(canopiesB));

    // Instanced boulders
    const rockCount = qualityLevel === 0 ? 18 : 36;
    const rocks = new THREE.InstancedMesh(new THREE.DodecahedronGeometry(1.4, 0), M.rock, rockCount);
    for (let i = 0; i < rockCount; i++) {
      dummy.position.set(-46 + Math.random() * 92, 0.5, 58 + Math.random() * 48);
      dummy.rotation.set(Math.random(), Math.random(), Math.random());
      dummy.scale.set(0.6 + Math.random() * 1.1, 0.45 + Math.random() * 0.7, 0.6 + Math.random() * 1.1);
      dummy.updateMatrix();
      rocks.setMatrixAt(i, dummy.matrix);
    }
    scene.add(track(rocks));

    // ------------------------------------------------------------------
    // DRIFTING CLOUDS & MONSOON RAIN
    // ------------------------------------------------------------------
    const cloudMat = new THREE.MeshBasicMaterial({ color: 0xfff0df, transparent: true, opacity: 0.72 });
    const cloudCount = qualityLevel === 0 ? 8 : 16;
    for (let i = 0; i < cloudCount; i++) {
      const cg = new THREE.Group();
      for (let p = 0; p < 3; p++) {
        const puff = new THREE.Mesh(new THREE.SphereGeometry(5 + Math.random() * 4, 8, 6), cloudMat);
        puff.scale.set(1.8, 0.55, 1.2);
        puff.position.set((p - 1) * 6, (Math.random() - 0.5) * 1.5, (Math.random() - 0.5) * 3);
        cg.add(puff);
      }
      cg.position.set(-140 + Math.random() * 280, 56 + Math.random() * 22, -140 + Math.random() * 280);
      scene.add(cg);
      clouds.push({ mesh: cg, speed: 1.2 + Math.random() * 1.8 });
    }

    const rainCount = 650;
    const rainPos = new Float32Array(rainCount * 3);
    for (let i = 0; i < rainCount; i++) {
      rainPos[i * 3] = (Math.random() - 0.5) * 60;
      rainPos[i * 3 + 1] = Math.random() * 28;
      rainPos[i * 3 + 2] = (Math.random() - 0.5) * 60;
    }
    const rainGeo = new THREE.BufferGeometry();
    rainGeo.setAttribute('position', new THREE.BufferAttribute(rainPos, 3));
    const rainMat = new THREE.PointsMaterial({ color: 0xcce8ff, size: 0.22, transparent: true, opacity: 0.65 });
    const rainPoints = new THREE.Points(rainGeo, rainMat);
    rainPoints.visible = false;
    scene.add(rainPoints);

    function updateWorld(dt, time, playerPos, weatherMode, activeCheckpointIdx, showCheckpoints) {
      river.position.y = -0.35 + Math.sin(time * 1.4) * 0.04;
      for (const b of boats) {
        b.mesh.position.y = -0.25 + Math.sin(time * 1.8 + b.phase) * 0.08;
        b.mesh.rotation.z = Math.sin(time * 1.2 + b.phase) * 0.04;
      }
      for (const d of diyas) {
        d.mesh.position.y = -0.16 + Math.sin(time * 2.5 + d.phase) * 0.04;
        d.mesh.position.z = d.baseZ + Math.sin(time * d.speed + d.phase) * 1.8;
      }
      for (const f of flags) {
        f.mesh.rotation.y = Math.sin(time * 4.5 + f.phase) * 0.22;
      }
      for (const c of clouds) {
        c.mesh.position.x += c.speed * dt;
        if (c.mesh.position.x > 160) c.mesh.position.x = -160;
      }
      for (const cp of checkpointMeshes) {
        cp.grp.visible = showCheckpoints;
        const isCurrent = cp.idx === activeCheckpointIdx;
        const isCleared = cp.idx < activeCheckpointIdx;
        cp.ring.rotation.z = time * (isCurrent ? 2.4 : 0.8);
        cp.ring.material.color.setHex(isCleared ? 0x2ed573 : (isCurrent ? 0x00d1b2 : 0xff7a18));
        cp.ring.material.emissive.setHex(isCleared ? 0x168042 : (isCurrent ? 0x00b89e : 0xaa3b00));
        cp.beam.visible = isCurrent;
      }
      rainPoints.visible = weatherMode === 'MONSOON';
      if (rainPoints.visible && playerPos) {
        rainPoints.position.set(playerPos.x, 0, playerPos.z);
        const arr = rainGeo.attributes.position.array;
        for (let i = 0; i < rainCount; i++) {
          arr[i * 3 + 1] -= 26 * dt;
          if (arr[i * 3 + 1] < 0) arr[i * 3 + 1] = 28;
        }
        rainGeo.attributes.position.needsUpdate = true;
      }
    }

    function setWetness(isWet) {
      M.asphalt.roughness = isWet ? 0.36 : 0.88;
      M.cobble.roughness = isWet ? 0.38 : 0.86;
      M.ghat.roughness = isWet ? 0.22 : 0.45;
      M.courtyard.roughness = isWet ? 0.34 : 0.74;
      M.grass.roughness = isWet ? 0.72 : 0.94;
    }

    return {
      colliders, vaults, climbs, waterZones,
      updateWorld,
      setWetness,
      cloudMat,
      districtCoords: DISTRICT_COORDS,
      trainingCheckpoints: TRAINING_CHECKPOINTS,
      assetCount,
      isFallback: false,
    };
  }

  /**
   * Guaranteed safe fallback Training Arena used if procedural textures or full world init ever fails.
   * Ensures a bright, navigable, detailed 3D scene instead of a black screen.
   */
  function buildFallbackWorld(scene) {
    const colliders = [];
    const vaults = [];
    const climbs = [];
    const waterZones = [];
    const sand = new THREE.MeshStandardMaterial({ color: 0xc98e57, roughness: 0.8 });
    const teal = new THREE.MeshStandardMaterial({ color: 0x00d1b2, roughness: 0.4 });
    const saffron = new THREE.MeshStandardMaterial({ color: 0xff7a18, roughness: 0.5 });
    const groundMat = new THREE.MeshStandardMaterial({ color: 0x5c7c46, roughness: 0.9 });

    const ground = new THREE.Mesh(new THREE.PlaneGeometry(160, 160), groundMat);
    ground.rotation.x = -Math.PI / 2;
    scene.add(ground);
    const floor = new THREE.Mesh(new THREE.BoxGeometry(50, 0.2, 50), sand);
    floor.position.y = -0.05;
    scene.add(floor);
    for (const az of [12, 6, 0]) {
      const archL = new THREE.Mesh(new THREE.BoxGeometry(0.6, 4.2, 0.6), saffron);
      archL.position.set(-3, 2.1, az);
      const archR = archL.clone(); archR.position.x = 3;
      const top = new THREE.Mesh(new THREE.BoxGeometry(6.6, 0.5, 0.7), teal);
      top.position.set(0, 4.2, az);
      scene.add(archL, archR, top);
    }
    return {
      colliders, vaults, climbs, waterZones,
      updateWorld: function () {},
      cloudMat: null,
      districtCoords: DISTRICT_COORDS,
      trainingCheckpoints: TRAINING_CHECKPOINTS,
      assetCount: 12,
      isFallback: true,
    };
  }

  global.BharatWorld = { buildWorld, buildFallbackWorld, DISTRICT_COORDS, TRAINING_CHECKPOINTS };
})(window);
