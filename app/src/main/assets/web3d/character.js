/* character.js — Articulated Procedural Third-Person Hero Rig (Temporary Preview Model)
 * Clearly identified procedural character until final licensed skeletal FBX/GLB assets are imported.
 * Supports 5 outfits, 5 accent colors, 5 headgear styles, 11 movement animations, and 5 emotes.
 */
(function (global) {
  const OUTFITS = {
    BANARAS_STRIDER: { torso: 0xff7a18, pants: 0x1f2b3e, trim: 0xffc247 },
    METRO_RUNNER:    { torso: 0x00b89e, pants: 0x121826, trim: 0x8cf5e5 },
    DESERT_SCOUT:    { torso: 0xd99a52, pants: 0x3e352b, trim: 0xf5e6c8 },
    MONSOON_RANGER:  { torso: 0x28a96b, pants: 0x1b2b29, trim: 0x88f5b5 },
    ROYAL_HERITAGE:  { torso: 0xb82948, pants: 0x1e1c2a, trim: 0xffc857 },
  };

  const ACCENTS = {
    SAFFRON: 0xff7a18,
    PEACOCK: 0x00d1b2,
    MARIGOLD: 0xffc247,
    LOTUS: 0xff5e9a,
    SKY: 0x5da9ff,
  };

  function createHeroRig() {
    const root = new THREE.Group();
    const bodyPivot = new THREE.Group();
    bodyPivot.position.y = 0.92;
    root.add(bodyPivot);

    const matTorso = new THREE.MeshStandardMaterial({ color: 0xff7a18, roughness: 0.52, metalness: 0.12 });
    const matPants = new THREE.MeshStandardMaterial({ color: 0x1f2b3e, roughness: 0.68, metalness: 0.08 });
    const matTrim = new THREE.MeshStandardMaterial({ color: 0xffc247, roughness: 0.35, metalness: 0.45 });
    const matAccent = new THREE.MeshStandardMaterial({ color: 0xff7a18, roughness: 0.30, metalness: 0.35, emissive: 0x331400, emissiveIntensity: 0.25 });
    const matSkin = new THREE.MeshStandardMaterial({ color: 0xc98b60, roughness: 0.62, metalness: 0.0 });
    const matHair = new THREE.MeshStandardMaterial({ color: 0x181519, roughness: 0.78 });
    const matBoot = new THREE.MeshStandardMaterial({ color: 0x151820, roughness: 0.55, metalness: 0.2 });

    const cast = (mesh) => { mesh.castShadow = true; mesh.receiveShadow = true; return mesh; };

    // Pelvis + Torso (tapered tactical kurta silhouette)
    const pelvis = cast(new THREE.Mesh(new THREE.CylinderGeometry(0.18, 0.20, 0.20, 12), matPants));
    pelvis.position.y = 0.02;
    bodyPivot.add(pelvis);

    const kurtaSkirt = cast(new THREE.Mesh(new THREE.CylinderGeometry(0.19, 0.24, 0.24, 14), matTorso));
    kurtaSkirt.position.y = -0.05;
    bodyPivot.add(kurtaSkirt);

    const torso = cast(new THREE.Mesh(new THREE.CylinderGeometry(0.24, 0.18, 0.48, 14), matTorso));
    torso.scale.set(1.0, 1.0, 0.68);
    torso.position.y = 0.30;
    bodyPivot.add(torso);

    // Collar + diagonal sash + tactical belt
    const belt = cast(new THREE.Mesh(new THREE.BoxGeometry(0.38, 0.06, 0.27), matBoot));
    belt.position.y = 0.07;
    bodyPivot.add(belt);
    const buckle = cast(new THREE.Mesh(new THREE.BoxGeometry(0.09, 0.07, 0.04), matAccent));
    buckle.position.set(0, 0.07, 0.14);
    bodyPivot.add(buckle);

    const sash = cast(new THREE.Mesh(new THREE.BoxGeometry(0.08, 0.56, 0.31), matAccent));
    sash.position.set(0.02, 0.31, 0);
    sash.rotation.z = 0.46;
    bodyPivot.add(sash);

    const collar = cast(new THREE.Mesh(new THREE.CylinderGeometry(0.10, 0.12, 0.07, 12), matTrim));
    collar.position.y = 0.56;
    bodyPivot.add(collar);

    // Lightweight backpack / parkour pack
    const pack = cast(new THREE.Mesh(new THREE.BoxGeometry(0.26, 0.30, 0.12), matBoot));
    pack.position.set(0, 0.33, -0.18);
    bodyPivot.add(pack);
    const packStripe = cast(new THREE.Mesh(new THREE.BoxGeometry(0.22, 0.04, 0.02), matAccent));
    packStripe.position.set(0, 0.42, -0.245);
    bodyPivot.add(packStripe);

    // Head group
    const headPivot = new THREE.Group();
    headPivot.position.y = 0.60;
    bodyPivot.add(headPivot);

    const head = cast(new THREE.Mesh(new THREE.SphereGeometry(0.135, 16, 14), matSkin));
    head.scale.set(0.95, 1.08, 0.98);
    head.position.y = 0.14;
    headPivot.add(head);

    const hair = cast(new THREE.Mesh(new THREE.SphereGeometry(0.142, 16, 10, 0, Math.PI * 2, 0, Math.PI * 0.55), matHair));
    hair.position.set(0, 0.155, -0.01);
    headPivot.add(hair);

    // Eyes
    const eyeMat = new THREE.MeshBasicMaterial({ color: 0x161215 });
    const eyeL = new THREE.Mesh(new THREE.SphereGeometry(0.016, 8, 8), eyeMat);
    const eyeR = eyeL.clone();
    eyeL.position.set(-0.046, 0.15, 0.118);
    eyeR.position.set(0.046, 0.15, 0.118);
    headPivot.add(eyeL, eyeR);

    // Headgear variants
    const headgearGroup = new THREE.Group();
    headPivot.add(headgearGroup);

    const visor = cast(new THREE.Mesh(new THREE.BoxGeometry(0.22, 0.055, 0.09), matAccent));
    visor.position.set(0, 0.155, 0.115);

    const turban = new THREE.Group();
    const tRing1 = cast(new THREE.Mesh(new THREE.TorusGeometry(0.138, 0.048, 10, 20), matAccent));
    tRing1.rotation.x = Math.PI / 2 - 0.12;
    tRing1.position.y = 0.23;
    const tRing2 = cast(new THREE.Mesh(new THREE.TorusGeometry(0.118, 0.046, 10, 18), matTrim));
    tRing2.rotation.x = Math.PI / 2 + 0.14;
    tRing2.position.y = 0.285;
    const tJewel = cast(new THREE.Mesh(new THREE.OctahedronGeometry(0.032), matTrim));
    tJewel.position.set(0, 0.26, 0.16);
    turban.add(tRing1, tRing2, tJewel);

    const cap = new THREE.Group();
    const capDome = cast(new THREE.Mesh(new THREE.SphereGeometry(0.148, 14, 10, 0, Math.PI * 2, 0, Math.PI * 0.5), matBoot));
    capDome.position.y = 0.17;
    const capBrim = cast(new THREE.Mesh(new THREE.BoxGeometry(0.21, 0.025, 0.14), matAccent));
    capBrim.position.set(0, 0.195, 0.15);
    cap.add(capDome, capBrim);

    const bandana = new THREE.Group();
    const bBand = cast(new THREE.Mesh(new THREE.CylinderGeometry(0.142, 0.142, 0.055, 16), matAccent));
    bBand.position.y = 0.215;
    const bTail = cast(new THREE.Mesh(new THREE.BoxGeometry(0.06, 0.22, 0.02), matAccent));
    bTail.position.set(0, 0.12, -0.155);
    bTail.rotation.x = 0.35;
    bandana.add(bBand, bTail);

    headgearGroup.add(visor, turban, cap, bandana);

    // Arms
    function makeArm(side) {
      const shoulder = new THREE.Group();
      shoulder.position.set(side * 0.28, 0.48, 0);
      const upper = cast(new THREE.Mesh(new THREE.CylinderGeometry(0.062, 0.054, 0.28, 10), matTorso));
      upper.position.y = -0.14;
      const elbow = new THREE.Group();
      elbow.position.y = -0.28;
      const forearm = cast(new THREE.Mesh(new THREE.CylinderGeometry(0.05, 0.044, 0.26, 10), matSkin));
      forearm.position.y = -0.13;
      const cuff = cast(new THREE.Mesh(new THREE.CylinderGeometry(0.052, 0.05, 0.06, 10), matAccent));
      cuff.position.y = -0.22;
      const hand = cast(new THREE.Mesh(new THREE.SphereGeometry(0.045, 10, 8), matSkin));
      hand.position.y = -0.28;
      elbow.add(forearm, cuff, hand);
      shoulder.add(upper, elbow);
      bodyPivot.add(shoulder);
      return { shoulder, elbow };
    }

    const armL = makeArm(-1);
    const armR = makeArm(1);

    // Legs
    function makeLeg(side) {
      const hip = new THREE.Group();
      hip.position.set(side * 0.115, -0.04, 0);
      const thigh = cast(new THREE.Mesh(new THREE.CylinderGeometry(0.078, 0.066, 0.42, 10), matPants));
      thigh.position.y = -0.21;
      const knee = new THREE.Group();
      knee.position.y = -0.42;
      const shin = cast(new THREE.Mesh(new THREE.CylinderGeometry(0.062, 0.052, 0.38, 10), matPants));
      shin.position.y = -0.19;
      const boot = cast(new THREE.Mesh(new THREE.BoxGeometry(0.115, 0.10, 0.22), matBoot));
      boot.position.set(0, -0.40, 0.04);
      const sole = cast(new THREE.Mesh(new THREE.BoxGeometry(0.12, 0.028, 0.23), matAccent));
      sole.position.set(0, -0.455, 0.04);
      knee.add(shin, boot, sole);
      hip.add(thigh, knee);
      bodyPivot.add(hip);
      return { hip, knee };
    }

    const legL = makeLeg(-1);
    const legR = makeLeg(1);

    // Lightweight ground contact shadow disc (keeps grounding crisp when shadows are disabled on WebView)
    const shadowMat = new THREE.MeshBasicMaterial({
      color: 0x05080f,
      transparent: true,
      opacity: 0.42,
      depthWrite: false,
    });
    const shadowDisc = new THREE.Mesh(new THREE.CircleGeometry(0.46, 18), shadowMat);
    shadowDisc.rotation.x = -Math.PI / 2;
    shadowDisc.position.y = 0.025;
    root.add(shadowDisc);

    // Subtle soft inner contact ring for depth
    const shadowInnerMat = new THREE.MeshBasicMaterial({
      color: 0x020408,
      transparent: true,
      opacity: 0.28,
      depthWrite: false,
    });
    const shadowInner = new THREE.Mesh(new THREE.CircleGeometry(0.24, 14), shadowInnerMat);
    shadowInner.rotation.x = -Math.PI / 2;
    shadowInner.position.y = 0.028;
    root.add(shadowInner);

    function applyCustomization(custom) {
      const o = OUTFITS[custom.outfit] || OUTFITS.BANARAS_STRIDER;
      const acc = ACCENTS[custom.accentColor] || ACCENTS.SAFFRON;
      matTorso.color.setHex(o.torso);
      matPants.color.setHex(o.pants);
      matTrim.color.setHex(o.trim);
      matAccent.color.setHex(acc);
      matAccent.emissive.setHex(acc);
      matAccent.emissiveIntensity = 0.22;

      visor.visible = custom.headgear === 'VISOR';
      turban.visible = custom.headgear === 'TURBAN';
      cap.visible = custom.headgear === 'CAP';
      bandana.visible = custom.headgear === 'BANDANA';
    }

    // Target pose buffer for smooth cross-state interpolation (no snapping)
    const T = {
      bodyY: 0.92, bodyRx: 0, bodyRy: 0, bodyRz: 0,
      headRx: 0, headRy: 0, headRz: 0,
      armLRx: 0, armLRy: 0, armLRz: 0.10,
      armRRx: 0, armRRy: 0, armRRz: -0.10,
      elbLRx: -0.18, elbLRz: 0,
      elbRRx: -0.18, elbRRz: 0,
      legLRx: 0, legLRz: 0,
      legRRx: 0, legRRz: 0,
      kneeLRx: 0, kneeRRx: 0,
    };

    function resetTarget() {
      T.bodyY = 0.92; T.bodyRx = 0; T.bodyRy = 0; T.bodyRz = 0;
      T.headRx = 0; T.headRy = 0; T.headRz = 0;
      T.armLRx = 0; T.armLRy = 0; T.armLRz = 0.10;
      T.armRRx = 0; T.armRRy = 0; T.armRRz = -0.10;
      T.elbLRx = -0.18; T.elbLRz = 0;
      T.elbRRx = -0.18; T.elbRRz = 0;
      T.legLRx = 0; T.legLRz = 0;
      T.legRRx = 0; T.legRRz = 0;
      T.kneeLRx = 0; T.kneeRRx = 0;
    }

    function lerpVal(cur, target, a) {
      return cur + (target - cur) * a;
    }

    function applyBlendedPose(alpha) {
      bodyPivot.position.y = lerpVal(bodyPivot.position.y, T.bodyY, alpha);
      bodyPivot.rotation.x = lerpVal(bodyPivot.rotation.x, T.bodyRx, alpha);
      bodyPivot.rotation.y = lerpVal(bodyPivot.rotation.y, T.bodyRy, alpha);
      bodyPivot.rotation.z = lerpVal(bodyPivot.rotation.z, T.bodyRz, alpha);

      headPivot.rotation.x = lerpVal(headPivot.rotation.x, T.headRx, alpha);
      headPivot.rotation.y = lerpVal(headPivot.rotation.y, T.headRy, alpha);
      headPivot.rotation.z = lerpVal(headPivot.rotation.z, T.headRz, alpha);

      armL.shoulder.rotation.x = lerpVal(armL.shoulder.rotation.x, T.armLRx, alpha);
      armL.shoulder.rotation.y = lerpVal(armL.shoulder.rotation.y, T.armLRy, alpha);
      armL.shoulder.rotation.z = lerpVal(armL.shoulder.rotation.z, T.armLRz, alpha);
      armR.shoulder.rotation.x = lerpVal(armR.shoulder.rotation.x, T.armRRx, alpha);
      armR.shoulder.rotation.y = lerpVal(armR.shoulder.rotation.y, T.armRRy, alpha);
      armR.shoulder.rotation.z = lerpVal(armR.shoulder.rotation.z, T.armRRz, alpha);

      armL.elbow.rotation.x = lerpVal(armL.elbow.rotation.x, T.elbLRx, alpha);
      armL.elbow.rotation.z = lerpVal(armL.elbow.rotation.z, T.elbLRz, alpha);
      armR.elbow.rotation.x = lerpVal(armR.elbow.rotation.x, T.elbRRx, alpha);
      armR.elbow.rotation.z = lerpVal(armR.elbow.rotation.z, T.elbRRz, alpha);

      legL.hip.rotation.x = lerpVal(legL.hip.rotation.x, T.legLRx, alpha);
      legL.hip.rotation.z = lerpVal(legL.hip.rotation.z, T.legLRz, alpha);
      legR.hip.rotation.x = lerpVal(legR.hip.rotation.x, T.legRRx, alpha);
      legR.hip.rotation.z = lerpVal(legR.hip.rotation.z, T.legRRz, alpha);

      legL.knee.rotation.x = lerpVal(legL.knee.rotation.x, T.kneeLRx, alpha);
      legR.knee.rotation.x = lerpVal(legR.knee.rotation.x, T.kneeRRx, alpha);
    }

    function animate(time, stateName, speed, activeEmote, dt, heightAboveGround) {
      resetTarget();
      const safeDt = typeof dt === 'number' && dt > 0 ? Math.min(0.08, dt) : 0.032;
      let blendRate = 12.0;

      if (stateName === 'EMOTE' && activeEmote) {
        blendRate = 9.0;
        if (activeEmote === 'NAMASTE') {
          T.armLRx = -1.15; T.armLRy = -0.45; T.armLRz = -0.25;
          T.armRRx = -1.15; T.armRRy = 0.45;  T.armRRz = 0.25;
          T.elbLRx = -1.15; T.elbRRx = -1.15;
          T.headRx = 0.18 + Math.sin(time * 3) * 0.05;
        } else if (activeEmote === 'WAVE') {
          T.armRRx = -0.4; T.armRRz = -2.5 + Math.sin(time * 9) * 0.32;
          T.elbRRx = 0; T.elbRRz = -0.2;
          T.headRz = -0.1;
        } else if (activeEmote === 'VICTORY') {
          T.armLRx = -0.2; T.armLRz = 2.75;
          T.armRRx = -0.2; T.armRRz = -2.75;
          T.bodyY = 0.92 + Math.abs(Math.sin(time * 6)) * 0.10;
        } else if (activeEmote === 'FLEX') {
          T.armLRz = 1.45; T.armRRz = -1.45;
          T.elbLRx = -1.7; T.elbLRz = 0.2;
          T.elbRRx = -1.7; T.elbRRz = -0.2;
          T.headRy = Math.sin(time * 2.5) * 0.2;
        } else if (activeEmote === 'MEDITATE') {
          T.bodyY = 0.62 + Math.sin(time * 2.2) * 0.04;
          T.legLRx = -1.25; T.legLRz = 0.45;
          T.legRRx = -1.25; T.legRRz = -0.45;
          T.kneeLRx = 1.65; T.kneeRRx = 1.65;
          T.armLRx = -0.45; T.armLRz = 0.35;
          T.armRRx = -0.45; T.armRRz = -0.35;
          T.elbLRx = -0.85; T.elbRRx = -0.85;
        }
      } else if (stateName === 'WALK' || stateName === 'RUN' || stateName === 'SPRINT') {
        const freq = stateName === 'SPRINT' ? 14 : (stateName === 'RUN' ? 10 : 6.5);
        const amp = stateName === 'SPRINT' ? 0.95 : (stateName === 'RUN' ? 0.72 : 0.42);
        const s = Math.sin(time * freq);
        const c = Math.cos(time * freq);
        blendRate = stateName === 'SPRINT' ? 18.0 : 14.5;
        T.legLRx = s * amp;
        T.legRRx = -s * amp;
        T.kneeLRx = Math.max(0, -c) * amp * 0.95;
        T.kneeRRx = Math.max(0, c) * amp * 0.95;
        T.armLRx = -s * amp * 0.85;
        T.armRRx = s * amp * 0.85;
        T.elbLRx = -0.35 - Math.max(0, -s) * 0.45;
        T.elbRRx = -0.35 - Math.max(0, s) * 0.45;
        T.bodyY = 0.92 + Math.abs(c) * (stateName === 'SPRINT' ? 0.08 : 0.045);
        T.bodyRx = stateName === 'SPRINT' ? 0.24 : (stateName === 'RUN' ? 0.12 : 0.04);
        T.bodyRz = s * (stateName === 'SPRINT' ? 0.055 : 0.025);
        T.headRx = -T.bodyRx * 0.45;
      } else if (stateName === 'JUMP') {
        blendRate = 16.0;
        T.bodyRx = 0.16;
        T.legLRx = -0.52; T.legRRx = 0.28;
        T.kneeLRx = 0.75; T.kneeRRx = 0.42;
        T.armLRx = -0.9; T.armLRz = 0.35;
        T.armRRx = -0.65; T.armRRz = -0.35;
      } else if (stateName === 'FALL') {
        blendRate = 10.0;
        const w = Math.sin(time * 9) * 0.08;
        T.bodyRx = -0.06;
        T.legLRx = -0.22 + w; T.legRRx = 0.24 - w;
        T.kneeLRx = 0.35; T.kneeRRx = 0.55;
        T.armLRx = -0.45; T.armLRz = 0.95 + w;
        T.armRRx = -0.45; T.armRRz = -0.95 - w;
        T.elbLRx = -0.4; T.elbRRx = -0.4;
      } else if (stateName === 'LAND') {
        blendRate = 22.0;
        T.bodyY = 0.68;
        T.bodyRx = 0.30;
        T.headRx = -0.20;
        T.legLRx = -0.78; T.legRRx = -0.78;
        T.kneeLRx = 1.32; T.kneeRRx = 1.32;
        T.armLRx = -0.35; T.armLRz = 0.32;
        T.armRRx = -0.35; T.armRRz = -0.32;
      } else if (stateName === 'CROUCH') {
        blendRate = 12.0;
        T.bodyY = 0.62;
        T.bodyRx = 0.25;
        T.headRx = -0.15;
        T.legLRx = -0.85; T.legRRx = -0.85;
        T.kneeLRx = 1.45; T.kneeRRx = 1.45;
        T.armLRx = -0.45; T.armRRx = -0.45;
      } else if (stateName === 'SLIDE') {
        blendRate = 18.0;
        T.bodyY = 0.46;
        T.bodyRx = -0.92;
        T.headRx = 0.65;
        T.legLRx = 0.65; T.legRRx = 0.20;
        T.kneeRRx = 1.15;
        T.armLRx = 0.45; T.armLRz = 0.5;
        T.armRRx = -0.55; T.armRRz = -0.4;
      } else if (stateName === 'VAULT') {
        blendRate = 18.0;
        T.bodyY = 1.12;
        T.bodyRx = 0.68;
        T.legLRx = -1.1; T.legRRx = -1.1;
        T.kneeLRx = 1.4; T.kneeRRx = 1.4;
        T.armLRx = -1.4; T.armRRx = -1.4;
      } else if (stateName === 'CLIMB') {
        blendRate = 14.0;
        const s = Math.sin(time * 10);
        T.armLRx = -2.1 + s * 0.45;
        T.armRRx = -2.1 - s * 0.45;
        T.legLRx = -0.6 - s * 0.45;
        T.legRRx = -0.6 + s * 0.45;
        T.kneeLRx = 0.85; T.kneeRRx = 0.85;
      } else if (stateName === 'SWIM') {
        blendRate = 10.0;
        T.bodyY = 0.66 + Math.sin(time * 4) * 0.05;
        T.bodyRx = 1.32;
        T.headRx = -0.85;
        const s = Math.sin(time * 7);
        T.armLRx = -1.8 + s * 0.9;
        T.armRRx = -1.8 - s * 0.9;
        T.legLRx = s * 0.4;
        T.legRRx = -s * 0.4;
      } else {
        // IDLE breathing
        blendRate = 10.0;
        const b = Math.sin(time * 2.1);
        T.bodyY = 0.92 + b * 0.014;
        T.armLRz = 0.11 + b * 0.025;
        T.armRRz = -0.11 - b * 0.025;
        T.headRy = Math.sin(time * 0.65) * 0.06;
      }

      const alpha = Math.min(1, blendRate * safeDt);
      applyBlendedPose(alpha);

      // Update contact shadow disc to stick to ground below hero and soften while airborne
      const h = typeof heightAboveGround === 'number' ? Math.max(0, heightAboveGround) : 0;
      const shScale = Math.max(0.45, 1.0 - h * 0.12);
      shadowDisc.position.y = -h + 0.025;
      shadowInner.position.y = -h + 0.028;
      shadowDisc.scale.set(shScale, shScale, 1);
      shadowInner.scale.set(shScale, shScale, 1);
      shadowMat.opacity = Math.max(0.10, 0.42 - h * 0.08);
      shadowInnerMat.opacity = Math.max(0.06, 0.28 - h * 0.06);
    }

    applyCustomization({ outfit: 'BANARAS_STRIDER', accentColor: 'SAFFRON', headgear: 'VISOR' });
    return { root, applyCustomization, animate, shadowDisc };
  }

  global.BharatCharacter = { createHeroRig };
})(window);
