/* npcs.js — Non-Combat Environmental NPC System (Temporary Procedural Rigs)
 * Lightweight shared-geometry pedestrians, shopkeepers, devotees, commuters,
 * station visitors, village residents, depot workers, and park hikers across all 7 districts.
 * Non-blocking (no player collision), distance-culled/throttled for WebView stability,
 * and configurable via crowdDensity (0=Off, 1=Low, 2=Medium, 3=High).
 */
(function (global) {
  'use strict';

  // Exact district-safe waypoints positioned on open walkways/courtyards away from building colliders
  const NPC_ROSTER = [
    // Tier 1 (Always visible at Low+ density — 1 per major zone)
    { id: 'banaras_1', district: 'BANARAS', tier: 1, role: 'Ghat Devotee',    greeting: 'Namaste! The river breeze feels peaceful today.',      outfit: 0xff8c2b, pants: 0xf0e4d0, head: 0xf4c24d, path: [[-66, 26], [-66, 38], [-62, 32]], speed: 1.35 },
    { id: 'market_1',  district: 'MARKET',  tier: 1, role: 'Chai Vendor',     greeting: 'Fresh masala chai at Heritage Bazaar!',              outfit: 0x00a896, pants: 0x263242, head: 0xffc247, path: [[32, 46]], idle: true },
    { id: 'metro_1',   district: 'METRO',   tier: 1, role: 'Tech Commuter',   greeting: 'Welcome to Modern Tech City Plaza.',                 outfit: 0x3f7cac, pants: 0x1a2232, head: 0x1c212b, path: [[50, 12], [50, -4], [54, 4]], speed: 1.8 },
    { id: 'village_1', district: 'VILLAGE', tier: 1, role: 'Gaon Elder',      greeting: 'Ram Ram! Enjoy the banyan shade.',                   outfit: 0xf2e9dc, pants: 0xe3d5c3, head: 0xff7a18, path: [[-50, -52], [-44, -46]], speed: 1.0 },
    { id: 'rail_1',    district: 'RAILWAY', tier: 1, role: 'Station Visitor', greeting: 'Waiting for the Bharat Junction express.',           outfit: 0xc84b31, pants: 0x222831, head: 0x181818, path: [[48, -42], [48, -56]], speed: 1.4 },
    { id: 'depot_1',   district: 'INDUSTRIAL', tier: 1, role: 'Depot Crew',   greeting: 'Keep clear of the gantry crane bay.',                outfit: 0xf2b749, pants: 0x2b3644, head: 0xffda3a, path: [[2, -56], [-10, -56]], speed: 1.5 },
    { id: 'forest_1',  district: 'FOREST',  tier: 1, role: 'Ridge Hiker',     greeting: 'Great view from the Aravalli watchtower.',           outfit: 0x2e8b57, pants: 0x3a322a, head: 0x805030, path: [[-4, 58], [6, 62], [-2, 68]], speed: 1.45 },
    { id: 'train_1',   district: 'TRAINING', tier: 1, role: 'Parkour Coach',  greeting: 'Hold Shift to sprint, E to vault, C to slide!',      outfit: 0xff7a18, pants: 0x1a2232, head: 0x00d1b2, path: [[-5, 16]], idle: true },

    // Tier 2 (Medium density — balanced default)
    { id: 'banaras_2', district: 'BANARAS', tier: 2, role: 'Boatman',         greeting: 'Morning aarti begins near the stone steps.',         outfit: 0xd94f4f, pants: 0xe6d6bc, head: 0xf5e6c8, path: [[-70, 22], [-70, 36]], speed: 1.25 },
    { id: 'banaras_3', district: 'BANARAS', tier: 2, role: 'Silk Pilgrim',    greeting: 'May your journey across Bharat be bright.',          outfit: 0xc23874, pants: 0xf2dfb6, head: 0x1e1918, path: [[-60, 36], [-56, 26]], speed: 1.3 },
    { id: 'market_2',  district: 'MARKET',  tier: 2, role: 'Spice Merchant',  greeting: 'Cardamom, saffron, and marigold garlands!',          outfit: 0xe08e2f, pants: 0x302924, head: 0xb82948, path: [[36, 48], [28, 42]], speed: 1.2 },
    { id: 'metro_2',   district: 'METRO',   tier: 2, role: 'Plaza Walker',    greeting: 'Try the glass skybridge view at dusk!',              outfit: 0x7b5ea7, pants: 0x1e2430, head: 0x1c181d, path: [[54, 16], [46, 16], [46, 2]], speed: 1.65 },
    { id: 'village_2', district: 'VILLAGE', tier: 2, role: 'Farmer',          greeting: 'Monsoon clouds are good for the fields.',            outfit: 0x7ea16b, pants: 0xf2ebd9, head: 0xf2e9dc, path: [[-54, -44], [-46, -40]], speed: 1.25 },
    { id: 'rail_2',    district: 'RAILWAY', tier: 2, role: 'Rail Porter',     greeting: 'Mind the twin tracks on the east platform.',         outfit: 0xd63638, pants: 0x2a2f3d, head: 0xffc247, path: [[52, -46], [44, -52]], speed: 1.55 },
    { id: 'depot_2',   district: 'INDUSTRIAL', tier: 2, role: 'Inspector',    greeting: 'All cargo containers secured for transit.',          outfit: 0x5da9ff, pants: 0x202733, head: 0xf5f5f5, path: [[-6, -60], [6, -60]], speed: 1.3 },
    { id: 'forest_2',  district: 'FOREST',  tier: 2, role: 'Bird Watcher',    greeting: 'Peacocks often gather near the ridge pines.',        outfit: 0x6b8e23, pants: 0x423a31, head: 0x2c4028, path: [[2, 54], [8, 60]], speed: 1.2 },

    // Tier 3 (High density — fuller living world on capable devices)
    { id: 'banaras_4', district: 'BANARAS', tier: 3, role: 'Flower Seller',   greeting: 'Fresh marigolds for the evening ghats!',             outfit: 0xffc247, pants: 0x6b2737, head: 0x1a1514, path: [[-63, 30]], idle: true },
    { id: 'market_3',  district: 'MARKET',  tier: 3, role: 'Bazaar Shopper',  greeting: 'Love the colorful lanterns hanging above!',          outfit: 0x4a90e2, pants: 0x232a38, head: 0x221b18, path: [[26, 48], [34, 42], [38, 50]], speed: 1.4 },
    { id: 'metro_3',   district: 'METRO',   tier: 3, role: 'Designer',        greeting: 'Best coffee shop is across the fountain.',           outfit: 0xe84c78, pants: 0x171c29, head: 0x21191a, path: [[48, 6], [56, 12]], speed: 1.55 },
    { id: 'village_3', district: 'VILLAGE', tier: 3, role: 'Potter',          greeting: 'Clay diyas baked fresh in the courtyard.',           outfit: 0xb06c42, pants: 0x3b2f26, head: 0xe6d3b3, path: [[-48, -50]], idle: true },
    { id: 'rail_3',    district: 'RAILWAY', tier: 3, role: 'Ticket Clerk',    greeting: 'Next departure is on Platform 1.',                   outfit: 0x2e4a7d, pants: 0x1c2330, head: 0x1e1b18, path: [[46, -40]], idle: true },
    { id: 'depot_3',   district: 'INDUSTRIAL', tier: 3, role: 'Crane Tech',   greeting: 'Steel silos keep the depot supplied.',               outfit: 0xff7a18, pants: 0x252d3a, head: 0xffd23f, path: [[8, -54], [-2, -52]], speed: 1.4 },
    { id: 'forest_3',  district: 'FOREST',  tier: 3, role: 'Trail Runner',    greeting: 'Steep climbs keep your stamina sharp!',              outfit: 0x00b89e, pants: 0x1b2428, head: 0x171717, path: [[-10, 56], [4, 56], [-4, 64]], speed: 2.35 },
    { id: 'market_4',  district: 'MARKET',  tier: 3, role: 'Musician',        greeting: 'Listen to the echo down the old lane.',              outfit: 0x8e44ad, pants: 0xebe0d0, head: 0xf4c24d, path: [[30, 44]], idle: true },
  ];

  function createNpcSystem(scene) {
    const group = new THREE.Group();
    group.name = 'bharat_npcs';
    scene.add(group);

    // Shared low-poly geometries (single allocation for entire crowd!)
    const gTorso = new THREE.CylinderGeometry(0.20, 0.23, 0.56, 8);
    const gHead  = new THREE.SphereGeometry(0.13, 8, 8);
    const gCap   = new THREE.CylinderGeometry(0.145, 0.145, 0.09, 8);
    const gLimb  = new THREE.BoxGeometry(0.10, 0.44, 0.10);
    const gLeg   = new THREE.BoxGeometry(0.12, 0.54, 0.12);
    const gShadow = new THREE.CircleGeometry(0.36, 12);

    const matSkin = new THREE.MeshStandardMaterial({ color: 0xc2865e, roughness: 0.72 });
    const matShadow = new THREE.MeshBasicMaterial({ color: 0x05080f, transparent: true, opacity: 0.34, depthWrite: false });
    const createdMats = [matSkin, matShadow];

    const npcs = [];
    for (let i = 0; i < NPC_ROSTER.length; i++) {
      const def = NPC_ROSTER[i];
      const matOutfit = new THREE.MeshStandardMaterial({ color: def.outfit, roughness: 0.78 });
      const matPants  = new THREE.MeshStandardMaterial({ color: def.pants, roughness: 0.85 });
      const matHead   = new THREE.MeshStandardMaterial({ color: def.head, roughness: 0.65 });
      createdMats.push(matOutfit, matPants, matHead);

      const root = new THREE.Group();
      const body = new THREE.Group();
      body.position.y = 0.86;
      root.add(body);

      const torso = new THREE.Mesh(gTorso, matOutfit);
      torso.position.y = 0.18;
      body.add(torso);

      const head = new THREE.Mesh(gHead, matSkin);
      head.position.y = 0.60;
      body.add(head);

      const cap = new THREE.Mesh(gCap, matHead);
      cap.position.y = 0.68;
      body.add(cap);

      const armL = new THREE.Mesh(gLimb, matOutfit);
      armL.position.set(-0.26, 0.22, 0);
      const armR = new THREE.Mesh(gLimb, matOutfit);
      armR.position.set(0.26, 0.22, 0);
      body.add(armL, armR);

      const legL = new THREE.Mesh(gLeg, matPants);
      legL.position.set(-0.09, -0.34, 0);
      const legR = new THREE.Mesh(gLeg, matPants);
      legR.position.set(0.09, -0.34, 0);
      body.add(legL, legR);

      const sh = new THREE.Mesh(gShadow, matShadow);
      sh.rotation.x = -Math.PI / 2;
      sh.position.y = 0.02;
      root.add(sh);

      const startPt = def.path[0];
      root.position.set(startPt[0], 0, startPt[1]);
      group.add(root);

      npcs.push({
        def,
        root,
        body,
        armL,
        armR,
        legL,
        legR,
        x: startPt[0],
        z: startPt[1],
        yaw: 0,
        wpIndex: def.path.length > 1 ? 1 : 0,
        waitTimer: 0,
        greetTimer: 0,
        phase: (i * 1.37) % (Math.PI * 2),
        active: true,
      });
    }

    let crowdDensity = 2; // 0=Off, 1=Low, 2=Med, 3=High
    let nearbyNpc = null;

    function setDensity(level) {
      const clamped = Math.max(0, Math.min(3, Math.round(Number(level) || 0)));
      crowdDensity = clamped;
      for (let i = 0; i < npcs.length; i++) {
        const shouldShow = clamped > 0 && npcs[i].def.tier <= clamped;
        npcs[i].active = shouldShow;
        npcs[i].root.visible = shouldShow;
      }
    }

    function update(dt, elapsed, playerPos, enabled) {
      nearbyNpc = null;
      if (!enabled || crowdDensity === 0) {
        group.visible = false;
        return null;
      }
      group.visible = true;

      let bestDist = 4.0;
      for (let i = 0; i < npcs.length; i++) {
        const n = npcs[i];
        if (!n.active) continue;

        const dxP = playerPos.x - n.x;
        const dzP = playerPos.z - n.z;
        const distSq = dxP * dxP + dzP * dzP;

        // Distance culling (>85m hidden, >48m frozen animation) for smooth WebView frame pacing
        if (distSq > 7225) {
          n.root.visible = false;
          continue;
        }
        n.root.visible = true;

        const dist = Math.sqrt(distSq);
        if (dist < bestDist) {
          bestDist = dist;
          nearbyNpc = n;
        }

        if (n.greetTimer > 0) {
          n.greetTimer -= dt;
          // Face player while greeting
          const targetYaw = Math.atan2(dxP, dzP);
          n.yaw = targetYaw;
          n.root.rotation.y = n.yaw;
          n.armR.rotation.x = -2.2 + Math.sin(elapsed * 10 + n.phase) * 0.35;
          n.armL.rotation.x = 0;
          n.legL.rotation.x = 0;
          n.legR.rotation.x = 0;
          continue;
        }

        if (distSq > 2304) continue; // >48m skip per-frame walk math

        let moving = false;
        if (!n.def.idle && n.def.path.length > 1) {
          if (n.waitTimer > 0) {
            n.waitTimer -= dt;
          } else {
            const wp = n.def.path[n.wpIndex];
            const dx = wp[0] - n.x;
            const dz = wp[1] - n.z;
            const d = Math.hypot(dx, dz);
            if (d < 0.35) {
              n.wpIndex = (n.wpIndex + 1) % n.def.path.length;
              n.waitTimer = 1.2 + (i % 3) * 0.9;
            } else {
              const spd = n.def.speed || 1.3;
              n.x += (dx / d) * spd * dt;
              n.z += (dz / d) * spd * dt;
              const targetYaw = Math.atan2(dx, dz);
              n.yaw = targetYaw;
              n.root.position.set(n.x, 0, n.z);
              n.root.rotation.y = n.yaw;
              moving = true;
            }
          }
        }

        // Gentle limb animation (walk cycle or calm breathing sway)
        if (moving) {
          const swing = Math.sin(elapsed * 6.5 + n.phase) * 0.48;
          n.legL.rotation.x = swing;
          n.legR.rotation.x = -swing;
          n.armL.rotation.x = -swing * 0.7;
          n.armR.rotation.x = swing * 0.7;
          n.body.position.y = 0.86 + Math.abs(Math.cos(elapsed * 6.5 + n.phase)) * 0.03;
        } else {
          const sway = Math.sin(elapsed * 1.9 + n.phase) * 0.05;
          n.legL.rotation.x *= 0.85;
          n.legR.rotation.x *= 0.85;
          n.armL.rotation.x = sway;
          n.armR.rotation.x = -sway;
          n.body.position.y = 0.86 + sway * 0.16;
        }
      }

      if (!nearbyNpc) return null;
      return {
        id: nearbyNpc.def.id,
        role: nearbyNpc.def.role,
        greeting: nearbyNpc.def.greeting,
      };
    }

    function greetNearest() {
      if (!nearbyNpc) return null;
      nearbyNpc.greetTimer = 2.6;
      return {
        id: nearbyNpc.def.id,
        role: nearbyNpc.def.role,
        greeting: nearbyNpc.def.greeting,
      };
    }

    function getActiveCount() {
      let c = 0;
      for (let i = 0; i < npcs.length; i++) if (npcs[i].active) c++;
      return c;
    }

    function dispose() {
      try {
        [gTorso, gHead, gCap, gLimb, gLeg, gShadow].forEach((g) => g.dispose && g.dispose());
        createdMats.forEach((m) => m.dispose && m.dispose());
        scene.remove(group);
      } catch (_) {}
    }

    setDensity(2);
    return {
      setDensity,
      update,
      greetNearest,
      getActiveCount,
      getTotalCount: () => npcs.length,
      dispose,
    };
  }

  global.BharatNpcs = { createNpcSystem, NPC_ROSTER };
})(window);
