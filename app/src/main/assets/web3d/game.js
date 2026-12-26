/* game.js — Bharat Battle Royale Real-Time Three.js WebGL 3D Preview Engine v4.0
 * Smooth pose blending, camera collision pullback, surface footsteps, FALL/LAND,
 * non-combat environmental NPCs, preview zoom, monsoon wet sheen, and WebView safety.
 * Clearly separate from native Unreal Engine 5.9 C++ source in /unreal_project/.
 */
(function (global) {
  'use strict';

  const VERSION_LABEL = 'BHARAT WEB3D PREVIEW v4.0';
  const PRESET_CONFIG = {
    LOW:    { shadowSize: 512,  shadows: false, pixelCap: 1.0,  fogFar: 95,  far: 165, worldQ: 0 },
    MEDIUM: { shadowSize: 1024, shadows: true,  pixelCap: 1.25, fogFar: 135, far: 210, worldQ: 1 },
    HIGH:   { shadowSize: 2048, shadows: true,  pixelCap: 1.75, fogFar: 185, far: 280, worldQ: 2 },
    ULTRA:  { shadowSize: 2048, shadows: true,  pixelCap: 2.0,  fogFar: 245, far: 360, worldQ: 2 },
  };

  const WEATHER_PALETTES = {
    CLEAR:   { sky: 0xf09f5e, horizon: 0xf7c994, fog: 0xe3a877, sun: 0xffd79e, sunInt: 2.25, hemiSky: 0xffe4bc, hemiGnd: 0x4f3e34, hemiInt: 0.95, cloud: 0xfff1e0, sunPos: [70, 58, 45] },
    DUSK:    { sky: 0x26294f, horizon: 0xd96b43, fog: 0x5c3e52, sun: 0xff8a4c, sunInt: 1.45, hemiSky: 0x7e6fa6, hemiGnd: 0x211b29, hemiInt: 0.72, cloud: 0xdca08b, sunPos: [-85, 22, 35] },
    MIST:    { sky: 0xc2d4d9, horizon: 0xdde7e8, fog: 0xcfdcde, sun: 0xfff5e4, sunInt: 1.55, hemiSky: 0xe2f0f2, hemiGnd: 0x5b6a66, hemiInt: 1.15, cloud: 0xf2f7f8, sunPos: [55, 72, 20] },
    MONSOON: { sky: 0x3b4d5d, horizon: 0x627788, fog: 0x536675, sun: 0xbad0e6, sunInt: 0.95, hemiSky: 0x7f98ad, hemiGnd: 0x252e33, hemiInt: 0.82, cloud: 0x7a8a96, sunPos: [40, 80, -30] },
  };

  function bridgeCall(method, payload) {
    try {
      const b = global.BharatBridge;
      if (b && typeof b[method] === 'function') {
        if (payload === undefined) b[method]();
        else if (typeof payload === 'string') b[method](payload);
        else b[method](JSON.stringify(payload));
      }
    } catch (err) {
      console.warn('[BharatWeb3D] Bridge call error:', method, err);
    }
  }

  function showFatalError(msg) {
    console.error('[BharatWeb3D] FATAL:', msg);
    const box = document.getElementById('webgl-error');
    const txt = document.getElementById('webgl-error-msg');
    if (box && txt) {
      txt.textContent = String(msg);
      box.style.display = 'flex';
    }
    bridgeCall('onError', String(msg));
  }

  function createWebGLRenderer(canvas) {
    const isAndroidBridge = !!global.BharatBridge;
    const attempts = isAndroidBridge
      ? [
          // Android WebView / emulator safe path first: avoids SwiftShader MSAA / high-perf GPU OOM crashes
          () => new THREE.WebGLRenderer({ canvas, antialias: false, powerPreference: 'default', alpha: false }),
          () => new THREE.WebGLRenderer({ canvas, antialias: false, powerPreference: 'low-power', alpha: false }),
        ]
      : [
          () => new THREE.WebGLRenderer({ canvas, antialias: true, powerPreference: 'high-performance', alpha: false }),
          () => new THREE.WebGLRenderer({ canvas, antialias: false, powerPreference: 'default', alpha: false }),
        ];
    if (typeof THREE.WebGL1Renderer === 'function') {
      attempts.push(() => new THREE.WebGL1Renderer({ canvas, antialias: false, alpha: false }));
    }
    let lastErr = null;
    for (let i = 0; i < attempts.length; i++) {
      try {
        const r = attempts[i]();
        if (r && r.getContext()) {
          return {
            renderer: r,
            tier: isAndroidBridge ? (i === 2 ? 'WebGL1 Android Safe' : 'WebGL Android Safe') : (i === 0 ? 'WebGL (High Perf)' : 'WebGL (Safe Mode)'),
          };
        }
      } catch (e) {
        lastErr = e;
      }
    }
    throw lastErr || new Error('No WebGL context available.');
  }

  // Prevent duplicate engine creation on hot reload / repeated page finished events
  if (global.__BHARAT_ENGINE_ACTIVE__) {
    return;
  }

  function createEngine() {
    if (!global.THREE) {
      showFatalError('Three.js runtime failed to load from offline assets.');
      return null;
    }

    const canvas = document.getElementById('gl-canvas');
    if (!canvas) {
      showFatalError('Missing #gl-canvas element in index.html.');
      return null;
    }

    let lastLoadingError = 'None';
    let renderer;
    let rendererTier = 'Unknown';
    try {
      const created = createWebGLRenderer(canvas);
      renderer = created.renderer;
      rendererTier = created.tier;
    } catch (e) {
      showFatalError('WebGL is unavailable on this device or browser renderer: ' + (e && e.message ? e.message : e));
      return null;
    }

    global.__BHARAT_ENGINE_ACTIVE__ = true;

    const gl = renderer.getContext();
    const isWebGL2 = (typeof WebGL2RenderingContext !== 'undefined') && (gl instanceof WebGL2RenderingContext);
    let contextLost = false;

    renderer.toneMapping = THREE.ACESFilmicToneMapping;
    renderer.toneMappingExposure = 1.08;
    if ('SRGBColorSpace' in THREE) {
      renderer.outputColorSpace = THREE.SRGBColorSpace;
    }
    // Avoid heavy PCFSoftShadowMap pass on Android WebView / emulator to stop renderer OOM kills
    const allowShadowsInitial = !global.BharatBridge;
    renderer.shadowMap.enabled = allowShadowsInitial;
    renderer.shadowMap.type = THREE.BasicShadowMap;

    const scene = new THREE.Scene();
    scene.background = new THREE.Color(0xe3a877);
    scene.fog = new THREE.FogExp2(0xe3a877, 0.0068);

    const camera = new THREE.PerspectiveCamera(58, 16 / 9, 0.25, 280);
    const camGoal = new THREE.Vector3();

    // Sky dome gradient shader (wrapped in fallback solid background on shader failure)
    const skyUniforms = {
      topColor: { value: new THREE.Color(0x2d6aa3) },
      midColor: { value: new THREE.Color(0xf09f5e) },
      bottomColor: { value: new THREE.Color(0xf7c994) },
    };
    let skyDome = null;
    try {
      skyDome = new THREE.Mesh(
        new THREE.SphereGeometry(280, 20, 14),
        new THREE.ShaderMaterial({
          side: THREE.BackSide,
          depthWrite: false,
          uniforms: skyUniforms,
          vertexShader:
            'varying vec3 vWorldPos;' +
            'void main(){ vec4 wp = modelMatrix * vec4(position,1.0); vWorldPos = wp.xyz; gl_Position = projectionMatrix * viewMatrix * wp; }',
          fragmentShader:
            'uniform vec3 topColor; uniform vec3 midColor; uniform vec3 bottomColor;' +
            'varying vec3 vWorldPos;' +
            'void main(){ float h = normalize(vWorldPos).y; vec3 col = mix(bottomColor, midColor, smoothstep(-0.08,0.18,h)); col = mix(col, topColor, smoothstep(0.14,0.72,h)); gl_FragColor = vec4(col,1.0); }',
        })
      );
      scene.add(skyDome);
    } catch (e) {
      lastLoadingError = 'Sky shader fallback: ' + e.message;
    }

    // Lighting rig
    const hemiLight = new THREE.HemisphereLight(0xffe4bc, 0x4f3e34, 0.98);
    scene.add(hemiLight);

    const sunLight = new THREE.DirectionalLight(0xffd79e, 2.25);
    sunLight.position.set(70, 58, 45);
    sunLight.castShadow = true;
    sunLight.shadow.mapSize.set(1024, 1024);
    sunLight.shadow.camera.near = 10;
    sunLight.shadow.camera.far = 220;
    const shD = 58;
    sunLight.shadow.camera.left = -shD;
    sunLight.shadow.camera.right = shD;
    sunLight.shadow.camera.top = shD;
    sunLight.shadow.camera.bottom = -shD;
    sunLight.shadow.bias = -0.0005;
    scene.add(sunLight);
    scene.add(sunLight.target);

    // Studio turntable lighting ('preview' mode)
    const studioGroup = new THREE.Group();
    const studioRim = new THREE.PointLight(0x00d1b2, 2.4, 12);
    studioRim.position.set(-2.4, 2.1, -1.8);
    const studioFill = new THREE.PointLight(0xff9c4a, 1.9, 10);
    studioFill.position.set(2.5, 2.0, 2.0);
    const pedestal = new THREE.Mesh(
      new THREE.CylinderGeometry(1.45, 1.65, 0.24, 32),
      new THREE.MeshStandardMaterial({ color: 0x1c2536, roughness: 0.35, metalness: 0.55 })
    );
    pedestal.position.set(0, -0.12, 0);
    pedestal.receiveShadow = true;
    const pedRing = new THREE.Mesh(
      new THREE.TorusGeometry(1.47, 0.035, 10, 48),
      new THREE.MeshBasicMaterial({ color: 0x00d1b2 })
    );
    pedRing.rotation.x = Math.PI / 2;
    pedRing.position.set(0, 0.0, 0);
    studioGroup.add(studioRim, studioFill, pedestal, pedRing);
    studioGroup.visible = false;
    scene.add(studioGroup);

    // Safe texture + world build (with automatic fallback Training Arena if anything throws)
    const maxAniso = global.BharatBridge ? 1 : Math.min(4, (renderer.capabilities && renderer.capabilities.getMaxAnisotropy) ? renderer.capabilities.getMaxAnisotropy() : 1);
    const buildQuality = global.BharatBridge ? 0 : 1;
    let world;
    let loadedAssets = 0;
    try {
      const tex = global.BharatTextures.buildTextures(maxAniso);
      loadedAssets += Object.keys(tex).length;
      world = global.BharatWorld.buildWorld(scene, tex, buildQuality);
      loadedAssets += world.assetCount || 0;
    } catch (e) {
      lastLoadingError = 'World fallback active: ' + (e && e.message ? e.message : e);
      console.error('[BharatWeb3D] Falling back to safe Training Arena:', e);
      world = global.BharatWorld.buildFallbackWorld(scene);
      loadedAssets += world.assetCount || 0;
    }

    // Hero character rig (temporary procedural preview model)
    let hero;
    try {
      hero = global.BharatCharacter.createHeroRig();
      scene.add(hero.root);
      loadedAssets += 1;
    } catch (e) {
      lastLoadingError = 'Hero rig error: ' + e.message;
      const g = new THREE.Group();
      g.add(new THREE.Mesh(new THREE.CylinderGeometry(0.35, 0.35, 1.7, 10), new THREE.MeshStandardMaterial({ color: 0xff7a18 })));
      scene.add(g);
      hero = { root: g, applyCustomization: function () {}, animate: function () {} };
    }

    // Non-combat environmental NPCs across all 7 districts + Training coach
    let npcSystem = null;
    try {
      if (global.BharatNpcs && typeof global.BharatNpcs.createNpcSystem === 'function') {
        npcSystem = global.BharatNpcs.createNpcSystem(scene);
        loadedAssets += npcSystem.getTotalCount();
      }
    } catch (e) {
      lastLoadingError = 'NPC init skipped: ' + e.message;
    }

    // Count loaded scene objects once
    let sceneObjectCount = 0;
    scene.traverse(function () { sceneObjectCount++; });

    const state = {
      viewMode: 'play',
      gameMode: 'EXPLORATION',
      paused: false,
      preset: 'MEDIUM',
      resScale: 0.85,
      fpsLimit: 60,
      weatherMode: 'CLEAR',
      timeOfDay: 16.8,
      sensitivity: 1.0,
      invertY: false,
      showFps: true,
      showTips: true,
      crowdDensity: 2,
      diagVisible: false,
      _crouchSlideLatched: false,
      customization: {
        outfit: 'BANARAS_STRIDER',
        accentColor: 'SAFFRON',
        headgear: 'VISOR',
        favoriteEmote: 'NAMASTE',
      },
    };

    const p = {
      x: -66, y: 0, z: 34,
      floorY: 0,
      vx: 0, vy: 0, vz: 0,
      yaw: -70,
      camYaw: -70,
      camPitch: 16,
      grounded: true,
      inWater: false,
      stamina: 1.0,
      moveState: 'IDLE',
      activeEmote: null,
      emoteTimer: 0,
      slideTimer: 0,
      vaultTimer: 0,
      climbTimer: 0,
      landTimer: 0,
      stepAccum: 0,
      climbTargetY: 0,
      currentDistrict: 'BANARAS',
      totalDistance: 0,
      peakSpeed: 0,
      cpIndex: 0,
      courseStarted: false,
      courseCompleted: false,
      courseTimer: 0,
      contextualAction: null,
      nearbyNpc: null,
      tutorialPrompt: 'Drag left joystick or WASD to move • Right-drag to look',
    };

    const input = {
      nativeX: 0, nativeY: 0,
      nativeSprint: false, nativeCrouch: false,
      keys: Object.create(null),
      jumpQueued: false,
      vaultQueued: false,
      previewYawOffset: 0,
      previewZoom: 3.55,
      dragging: false,
      dragPointerId: null,
      lastX: 0, lastY: 0,
    };

    const isStandalone = !global.BharatBridge;

    function getViewportSize() {
      const w = Math.max(2, Math.floor(canvas.clientWidth || global.innerWidth || 360));
      const h = Math.max(2, Math.floor(canvas.clientHeight || global.innerHeight || 640));
      return { w, h };
    }

    function applyQualityAndResize() {
      const cfg = PRESET_CONFIG[state.preset] || PRESET_CONFIG.MEDIUM;
      const sz = getViewportSize();
      const baseDpr = global.devicePixelRatio || 1;
      const dprCap = global.BharatBridge ? 1.0 : cfg.pixelCap;
      const dpr = Math.max(0.65, Math.min(dprCap, baseDpr) * Math.max(0.6, Math.min(1.0, state.resScale || 0.85)));
      renderer.setPixelRatio(dpr);
      renderer.setSize(sz.w, sz.h, false);
      camera.aspect = sz.w / sz.h;
      camera.far = cfg.far;
      camera.updateProjectionMatrix();

      // Shadows only on desktop or explicit HIGH/ULTRA with non-WebView GPU to protect renderer RAM
      const enableShadows = !contextLost && (!global.BharatBridge ? cfg.shadows : (state.preset === 'ULTRA'));
      renderer.shadowMap.enabled = enableShadows;
      sunLight.castShadow = enableShadows;
      const targetShadowSize = global.BharatBridge ? 512 : cfg.shadowSize;
      if (enableShadows && sunLight.shadow.mapSize.x !== targetShadowSize) {
        sunLight.shadow.mapSize.set(targetShadowSize, targetShadowSize);
        if (sunLight.shadow.map) {
          sunLight.shadow.map.dispose();
          sunLight.shadow.map = null;
        }
      }
      applyEnvironmentLighting();
    }

    function applyEnvironmentLighting() {
      const pal = WEATHER_PALETTES[state.weatherMode] || WEATHER_PALETTES.CLEAR;
      const cfg = PRESET_CONFIG[state.preset] || PRESET_CONFIG.MEDIUM;

      if (state.viewMode === 'preview') {
        scene.background.setHex(0x0c1424);
        scene.fog = new THREE.FogExp2(0x0c1424, 0.032);
        hemiLight.color.setHex(0xc8dcf5);
        hemiLight.groundColor.setHex(0x1e1828);
        hemiLight.intensity = 1.05;
        sunLight.color.setHex(0xffead2);
        sunLight.intensity = 1.9;
        sunLight.position.set(4, 6, 5);
        if (skyDome) skyDome.visible = false;
        studioGroup.visible = true;
        return;
      }

      if (skyDome) skyDome.visible = true;
      studioGroup.visible = false;

      let tod = Number(state.timeOfDay);
      if (isNaN(tod)) tod = 16.8;
      const isNight = tod < 5.5 || tod > 19.5;
      const skyHex = isNight ? 0x101830 : pal.sky;
      const fogHex = isNight ? 0x141d33 : pal.fog;
      const topHex = isNight ? 0x070c1c : (state.weatherMode === 'MONSOON' ? 0x24313d : (state.weatherMode === 'DUSK' ? 0x161736 : 0x2d6aa3));

      scene.background.setHex(fogHex);
      const density = state.weatherMode === 'MIST' ? 0.0135 : (state.weatherMode === 'MONSOON' ? 0.0105 : 1.05 / Math.max(85, cfg.fogFar));
      scene.fog = new THREE.FogExp2(fogHex, density);

      skyUniforms.topColor.value.setHex(topHex);
      skyUniforms.midColor.value.setHex(skyHex);
      skyUniforms.bottomColor.value.setHex(isNight ? 0x1a2640 : pal.horizon);

      sunLight.color.setHex(isNight ? 0x8eaee8 : pal.sun);
      sunLight.intensity = isNight ? 0.68 : pal.sunInt;
      hemiLight.color.setHex(isNight ? 0x455a88 : pal.hemiSky);
      hemiLight.groundColor.setHex(pal.hemiGnd);
      hemiLight.intensity = isNight ? 0.58 : pal.hemiInt;
      if (world.cloudMat) world.cloudMat.color.setHex(isNight ? 0x3b4863 : pal.cloud);
      if (typeof world.setWetness === 'function') world.setWetness(state.weatherMode === 'MONSOON');
    }

    function detectSurface() {
      if (p.inWater) return 'WATER';
      if (p.y > 0.65 && p.currentDistrict === 'TRAINING') return 'WOOD';
      if (p.currentDistrict === 'BANARAS' || p.currentDistrict === 'MARKET') return 'STONE';
      if (p.currentDistrict === 'METRO' || p.currentDistrict === 'INDUSTRIAL') return 'ASPHALT';
      if (p.currentDistrict === 'RAILWAY') return 'COBBLE';
      return 'GRASS';
    }

    function greetNearbyNpc() {
      if (!npcSystem) return null;
      const g = npcSystem.greetNearest();
      if (g) {
        p.tutorialPrompt = g.role + ': "' + g.greeting + '"';
        bridgeCall('onNpcGreet', g.role + ': ' + g.greeting);
      }
      return g;
    }

    function zoomPreview(delta) {
      input.previewZoom = Math.max(2.15, Math.min(5.6, input.previewZoom + (Number(delta) || 0)));
    }

    function teleportToDistrict(districtId) {
      const d = world.districtCoords[districtId] || world.districtCoords.BANARAS;
      p.x = d.spawnX; p.y = 0; p.z = d.spawnZ;
      p.vx = 0; p.vy = 0; p.vz = 0;
      p.yaw = d.yaw; p.camYaw = d.yaw; p.camPitch = 16;
      p.grounded = true; p.inWater = false;
      p.slideTimer = 0; p.vaultTimer = 0; p.climbTimer = 0;
      p.currentDistrict = districtId in world.districtCoords ? districtId : 'BANARAS';
      p.tutorialPrompt = 'Entered ' + d.name + ' • Tap mini-map to fast travel';
      // Snap camera behind player immediately so first frame is never aimed away
      const yawR = p.camYaw * Math.PI / 180;
      camera.position.set(p.x + Math.sin(yawR) * 6.4, p.y + 3.2, p.z + Math.cos(yawR) * 6.4);
      camera.lookAt(p.x, p.y + 1.5, p.z);
      bridgeCall('onDistrictEnter', p.currentDistrict);
    }

    function restartCourse() {
      p.cpIndex = 0;
      p.courseStarted = false;
      p.courseCompleted = false;
      p.courseTimer = 0;
      p.activeEmote = null;
      p.emoteTimer = 0;
      teleportToDistrict('TRAINING');
      p.tutorialPrompt = world.trainingCheckpoints[0].hint;
    }

    function setViewMode(mode, gameMode, districtId) {
      state.viewMode = mode || 'play';
      if (gameMode) state.gameMode = gameMode;
      if (state.viewMode === 'preview') {
        hero.root.position.set(0, 0, 0);
        hero.root.rotation.set(0, 0, 0);
        camera.position.set(0, 1.38, input.previewZoom);
        camera.lookAt(0, 1.02, 0);
        state.paused = false;
      } else if (state.viewMode === 'menu') {
        hero.root.position.set(-64.5, 0.25, 31.0);
        hero.root.rotation.set(0, -1.35, 0);
        camera.position.set(-76, 11.5, 42);
        camera.lookAt(-58, 4.5, 22);
        state.paused = false;
      } else {
        const target = districtId || (state.gameMode === 'TRAINING' ? 'TRAINING' : 'BANARAS');
        if (state.gameMode === 'TRAINING') restartCourse();
        else teleportToDistrict(target);
      }
      applyEnvironmentLighting();
      if (!contextLost) renderer.render(scene, camera);
    }

    function resolveDistrict() {
      let best = p.currentDistrict;
      let bestDist = Infinity;
      const keys = Object.keys(world.districtCoords);
      for (let i = 0; i < keys.length; i++) {
        const id = keys[i];
        const dc = world.districtCoords[id];
        const dist = Math.hypot(p.x - dc.x, p.z - dc.z);
        if (dist < dc.r && dist < bestDist) { bestDist = dist; best = id; }
      }
      if (best !== p.currentDistrict) {
        p.currentDistrict = best;
        p.tutorialPrompt = 'Discovered ' + world.districtCoords[best].name;
        bridgeCall('onDistrictEnter', best);
      }
    }

    function findNearbyVault() {
      for (let i = 0; i < world.vaults.length; i++) {
        const v = world.vaults[i];
        if (Math.abs(p.x - v.x) < v.w / 2 + 0.9 && Math.abs(p.z - v.z) < v.d / 2 + 1.0 && p.y < v.h + 0.4) return v;
      }
      return null;
    }

    function findNearbyClimb() {
      for (let i = 0; i < world.climbs.length; i++) {
        const c = world.climbs[i];
        if (Math.abs(p.x - c.x) < c.w / 2 + 0.85 && Math.abs(p.z - c.z) < c.d / 2 + 0.85 && p.y < c.topY - 0.5) return c;
      }
      return null;
    }

    function isInWater(x, z) {
      for (let i = 0; i < world.waterZones.length; i++) {
        const wz = world.waterZones[i];
        if (x >= wz.minX && x <= wz.maxX && z >= wz.minZ && z <= wz.maxZ) return wz;
      }
      return null;
    }

    function triggerVaultOrClimb() {
      if (p.vaultTimer > 0 || p.climbTimer > 0) return;
      const cl = findNearbyClimb();
      if (cl) {
        p.climbTimer = 0.72; p.climbTargetY = cl.topY; p.activeEmote = null; p.moveState = 'CLIMB';
        bridgeCall('onAction', 'CLIMB'); return;
      }
      const v = findNearbyVault();
      if (v) {
        p.vaultTimer = 0.42; p.vy = 4.2; p.activeEmote = null; p.moveState = 'VAULT';
        bridgeCall('onAction', 'VAULT'); return;
      }
      if (p.grounded) { p.vy = 7.4; p.grounded = false; p.moveState = 'JUMP'; bridgeCall('onAction', 'JUMP'); }
    }

    function triggerJump() {
      if (p.inWater) { p.vy = 3.2; return; }
      if (p.vaultTimer > 0 || p.climbTimer > 0) return;
      if (findNearbyVault()) { triggerVaultOrClimb(); return; }
      if (p.grounded) {
        p.vy = 8.4; p.grounded = false; p.slideTimer = 0; p.activeEmote = null; p.moveState = 'JUMP';
        bridgeCall('onAction', 'JUMP');
      }
    }

    function playEmote(emoteName) {
      if (!emoteName) return;
      p.activeEmote = emoteName;
      p.emoteTimer = emoteName === 'MEDITATE' ? 3.2 : 2.2;
      p.moveState = 'EMOTE';
      bridgeCall('onAction', 'EMOTE');
    }

    function stepPhysics(dt) {
      let mx = input.nativeX, my = input.nativeY;
      if (input.keys.KeyW || input.keys.ArrowUp) my += 1;
      if (input.keys.KeyS || input.keys.ArrowDown) my -= 1;
      if (input.keys.KeyA || input.keys.ArrowLeft) mx -= 1;
      if (input.keys.KeyD || input.keys.ArrowRight) mx += 1;
      const mag = Math.hypot(mx, my);
      if (mag > 1) { mx /= mag; my /= mag; }

      const wantSprint = input.nativeSprint || !!input.keys.ShiftLeft || !!input.keys.ShiftRight;
      const wantCrouch = input.nativeCrouch || !!input.keys.KeyC;

      if (input.jumpQueued) { input.jumpQueued = false; triggerJump(); }
      if (input.vaultQueued) { input.vaultQueued = false; triggerVaultOrClimb(); }

      if (mag > 0.15 && p.activeEmote) { p.activeEmote = null; p.emoteTimer = 0; }
      if (p.emoteTimer > 0) { p.emoteTimer -= dt; if (p.emoteTimer <= 0) p.activeEmote = null; }
      if (p.landTimer > 0) { p.landTimer = Math.max(0, p.landTimer - dt); }

      p.contextualAction = findNearbyClimb() ? 'CLIMB' : (findNearbyVault() ? 'VAULT' : (p.nearbyNpc ? 'GREET' : null));

      if (p.climbTimer > 0) {
        p.climbTimer -= dt;
        p.y += (p.climbTargetY - p.y) * Math.min(1, dt * 8.5);
        p.vy = 0; p.moveState = 'CLIMB';
        if (p.climbTimer <= 0) { p.y = p.climbTargetY; p.grounded = true; }
        return;
      }

      const yawRad = p.camYaw * Math.PI / 180;
      const fwdX = -Math.sin(yawRad), fwdZ = -Math.cos(yawRad);
      const rightX = Math.cos(yawRad), rightZ = -Math.sin(yawRad);

      if (p.vaultTimer > 0) {
        p.vaultTimer -= dt;
        p.x += fwdX * 7.2 * dt; p.z += fwdZ * 7.2 * dt;
        p.y += p.vy * dt; p.vy -= 14 * dt; p.moveState = 'VAULT';
        if (p.y < 0) { p.y = 0; p.vy = 0; p.grounded = true; }
        return;
      }

      const wz = isInWater(p.x, p.z);
      p.inWater = !!wz && p.y <= wz.surfaceY + 0.55;

      const horizSpeed = Math.hypot(p.vx, p.vz);
      if (wantCrouch && p.grounded && !p.inWater && horizSpeed > 5.8 && p.slideTimer <= 0 && !state._crouchSlideLatched) {
        p.slideTimer = 0.65; state._crouchSlideLatched = true; bridgeCall('onAction', 'SLIDE');
      }
      if (!wantCrouch) state._crouchSlideLatched = false;

      const sprinting = wantSprint && mag > 0.15 && p.stamina > 0.08 && !wantCrouch && !p.inWater;
      if (sprinting) p.stamina = Math.max(0, p.stamina - dt * 0.22);
      else p.stamina = Math.min(1, p.stamina + dt * 0.18);

      let targetSpeed = 0;
      if (p.slideTimer > 0) { p.slideTimer -= dt; targetSpeed = 9.2 * (p.slideTimer / 0.65 + 0.3); }
      else if (mag > 0.05) {
        if (p.inWater) targetSpeed = 4.2 * mag;
        else if (wantCrouch) targetSpeed = 3.2 * mag;
        else if (sprinting) targetSpeed = 10.6 * mag;
        else if (mag > 0.65) targetSpeed = 7.0 * mag;
        else targetSpeed = 3.8 * mag;
      }

      let wishX = rightX * mx + fwdX * my, wishZ = rightZ * mx + fwdZ * my;
      const wLen = Math.hypot(wishX, wishZ);
      if (wLen > 0.001) { wishX /= wLen; wishZ /= wLen; }

      if (p.slideTimer > 0) {
        const curLen = Math.hypot(p.vx, p.vz) || 1;
        p.vx = (p.vx / curLen) * targetSpeed; p.vz = (p.vz / curLen) * targetSpeed;
      } else {
        const accel = p.grounded ? 14 : 6;
        p.vx += (wishX * targetSpeed - p.vx) * Math.min(1, accel * dt);
        p.vz += (wishZ * targetSpeed - p.vz) * Math.min(1, accel * dt);
      }

      const prevX = p.x, prevZ = p.z;
      const nextX = Math.max(-124, Math.min(124, p.x + p.vx * dt));
      const nextZ = Math.max(-118, Math.min(118, p.z + p.vz * dt));
      const pHeight = (wantCrouch || p.slideTimer > 0) ? 1.15 : 1.78;
      const radius = 0.44;
      let hitX = false, hitZ = false, floorY = 0;

      for (let i = 0; i < world.colliders.length; i++) {
        const c = world.colliders[i];
        if (nextX >= c.minX - radius * 0.6 && nextX <= c.maxX + radius * 0.6 &&
            nextZ >= c.minZ - radius * 0.6 && nextZ <= c.maxZ + radius * 0.6) {
          if (p.y >= c.maxY - 0.55 && p.vy <= 0.2 && c.maxY > floorY) floorY = c.maxY;
        }
        if (c.tag === 'slide_beam' && (wantCrouch || p.slideTimer > 0)) continue;
        if (p.y + pHeight > c.minY + 0.08 && p.y < c.maxY - 0.15) {
          if (nextX + radius > c.minX && nextX - radius < c.maxX && p.z + radius > c.minZ && p.z - radius < c.maxZ) hitX = true;
          if (p.x + radius > c.minX && p.x - radius < c.maxX && nextZ + radius > c.minZ && nextZ - radius < c.maxZ) hitZ = true;
        }
      }

      if (!hitX) p.x = nextX; else p.vx = 0;
      if (!hitZ) p.z = nextZ; else p.vz = 0;

      const wasGrounded = p.grounded;
      const prevVy = p.vy;
      p.floorY = floorY;

      if (p.inWater) {
        p.vy += ((wz.surfaceY - 0.55) - p.y) * 5.0 * dt;
        p.vy *= 0.88; p.y += p.vy * dt; p.grounded = false;
      } else {
        p.vy -= 21.0 * dt; p.y += p.vy * dt;
        if (p.y <= floorY) {
          p.y = floorY; p.vy = 0; p.grounded = true;
          if (!wasGrounded && prevVy < -3.2) {
            p.landTimer = 0.22;
            bridgeCall('onAction', 'LAND');
          }
        } else {
          p.grounded = false;
        }
      }

      const moved = Math.hypot(p.x - prevX, p.z - prevZ);
      p.totalDistance += moved;
      const spd = Math.hypot(p.vx, p.vz);
      if (spd > p.peakSpeed) p.peakSpeed = spd;
      if (spd > 0.35) {
        const targetYaw = Math.atan2(p.vx, p.vz) * 180 / Math.PI;
        const diff = ((targetYaw - p.yaw + 540) % 360) - 180;
        p.yaw += diff * Math.min(1, dt * 11);
      }

      // Surface-aware throttled footstep audio triggers synced with locomotion cadence
      if ((p.grounded || p.inWater) && spd > 0.9 && p.slideTimer <= 0) {
        p.stepAccum += moved;
        const stride = p.inWater ? 1.85 : (spd > 8.2 ? 2.15 : (spd > 4.6 ? 1.9 : 1.55));
        if (p.stepAccum >= stride) {
          p.stepAccum = 0;
          bridgeCall('onFootstep', detectSurface());
        }
      } else if (spd < 0.6) {
        p.stepAccum = 0;
      }

      if (p.activeEmote) p.moveState = 'EMOTE';
      else if (p.inWater) p.moveState = 'SWIM';
      else if (p.slideTimer > 0) p.moveState = 'SLIDE';
      else if (!p.grounded) p.moveState = p.vy < -2.2 ? 'FALL' : 'JUMP';
      else if (p.landTimer > 0 && spd < 3.0) p.moveState = 'LAND';
      else if (wantCrouch) p.moveState = 'CROUCH';
      else if (spd > 8.2) p.moveState = 'SPRINT';
      else if (spd > 4.6) p.moveState = 'RUN';
      else if (spd > 0.35) p.moveState = 'WALK';
      else p.moveState = 'IDLE';

      resolveDistrict();

      if (state.gameMode === 'TRAINING' && !p.courseCompleted) {
        const cps = world.trainingCheckpoints;
        if (p.cpIndex < cps.length) {
          const cp = cps[p.cpIndex];
          const dCp = Math.hypot(p.x - cp.x, p.z - cp.z);
          if (p.cpIndex === 0 && !p.courseStarted && moved > 0.02) p.courseStarted = true;
          if (p.courseStarted) p.courseTimer += dt;
          if (dCp < 2.8 && Math.abs(p.y - (cp.y - 1.4)) < 2.6) {
            p.cpIndex++;
            bridgeCall('onCheckpoint', p.cpIndex);
            if (p.cpIndex >= cps.length) {
              p.courseCompleted = true;
              const avgSpd = p.courseTimer > 0.1 ? (p.totalDistance / p.courseTimer) : 0;
              bridgeCall('onCourseComplete', {
                completionTimeSec: p.courseTimer,
                checkpointsCleared: cps.length,
                totalCheckpoints: cps.length,
                averageSpeed: avgSpd,
                totalDistance: p.totalDistance,
                peakSpeed: p.peakSpeed,
              });
            } else {
              p.tutorialPrompt = cps[p.cpIndex].hint;
            }
          }
        }
      }
    }

    function resolveCameraCollision(ox, oy, oz, gx, gy, gz) {
      // Sample ray segment from player shoulder target to desired camera position
      // Pull camera forward before any tall solid collider so view never clips inside buildings
      const cols = world.colliders;
      let bestT = 1.0;
      const steps = 6;
      for (let s = 1; s <= steps; s++) {
        const t = s / steps;
        const sx = ox + (gx - ox) * t;
        const sy = oy + (gy - oy) * t;
        const sz = oz + (gz - oz) * t;
        for (let i = 0; i < cols.length; i++) {
          const c = cols[i];
          if (c.tag === 'slide_beam' || (c.maxY - c.minY) < 1.35) continue;
          if (sx >= c.minX - 0.35 && sx <= c.maxX + 0.35 &&
              sy >= c.minY && sy <= c.maxY + 0.25 &&
              sz >= c.minZ - 0.35 && sz <= c.maxZ + 0.35) {
            bestT = Math.max(0.28, (s - 1) / steps);
            return bestT;
          }
        }
      }
      return bestT;
    }

    let thunderTimer = 7.5;
    let thunderFlash = 0;

    function updateCamera(time, dt) {
      if (state.viewMode === 'preview') {
        const angle = (input.previewYawOffset * Math.PI / 180) + Math.sin(time * 0.45) * 0.16;
        const zDist = input.previewZoom;
        const focusY = zDist < 2.8 ? 1.28 : 1.02;
        camera.position.set(Math.sin(angle) * zDist, 1.38 - (zDist - 3.55) * 0.08, Math.cos(angle) * zDist);
        camera.lookAt(0, focusY, 0);
        sunLight.target.position.set(0, 0.9, 0);
        return;
      }
      if (state.viewMode === 'menu') {
        const a = time * 0.14;
        camera.position.set(-70 + Math.cos(a) * 26, 12.2 + Math.sin(a * 0.7) * 2.0, 24 + Math.sin(a) * 24);
        camera.lookAt(-58, 4.5, 22);
        sunLight.position.set(-58 + 65, 52, 22 + 45);
        sunLight.target.position.set(-58, 0, 22);
        return;
      }
      const yawR = p.camYaw * Math.PI / 180;
      const pitchR = Math.max(-10, Math.min(56, p.camPitch)) * Math.PI / 180;
      const camDist = p.inWater ? 5.6 : 6.5;
      const ty = p.y + (p.moveState === 'CROUCH' || p.moveState === 'SLIDE' ? 1.15 : 1.55);
      const gx = p.x + Math.sin(yawR) * Math.cos(pitchR) * camDist;
      const gy = Math.max(0.85, ty + Math.sin(pitchR) * camDist);
      const gz = p.z + Math.cos(yawR) * Math.cos(pitchR) * camDist;

      const safeT = resolveCameraCollision(p.x, ty, p.z, gx, gy, gz);
      camGoal.set(
        p.x + (gx - p.x) * safeT,
        Math.max(0.75, ty + (gy - ty) * safeT),
        p.z + (gz - p.z) * safeT
      );
      camera.position.lerp(camGoal, safeT < 0.99 ? 0.55 : 0.28);
      camera.lookAt(p.x, ty, p.z);

      const pal = WEATHER_PALETTES[state.weatherMode] || WEATHER_PALETTES.CLEAR;
      if (state.weatherMode === 'MONSOON') {
        thunderTimer -= dt || 0.016;
        if (thunderTimer <= 0) {
          thunderTimer = 8.0 + Math.random() * 11.0;
          thunderFlash = 0.22;
        }
        if (thunderFlash > 0) {
          thunderFlash = Math.max(0, thunderFlash - (dt || 0.016));
          sunLight.intensity = pal.sunInt + thunderFlash * 8.5;
        } else {
          sunLight.intensity = pal.sunInt;
        }
      }
      sunLight.position.set(p.x + pal.sunPos[0] * 0.85, pal.sunPos[1], p.z + pal.sunPos[2] * 0.85);
      sunLight.target.position.set(p.x, p.y, p.z);
    }

    function updateDiagnostics(fps, frameMs) {
      const set = (id, v) => { const el = document.getElementById(id); if (el) el.textContent = v; };
      const sz = getViewportSize();
      set('dg-renderer', rendererTier + (world.isFallback ? ' [FALLBACK]' : ''));
      set('dg-webgl', contextLost ? 'LOST' : (isWebGL2 ? 'WebGL 2.0 OK' : 'WebGL 1.0 OK'));
      set('dg-scene', state.viewMode + ' • ' + p.currentDistrict);
      set('dg-camera', camera.position.x.toFixed(1) + ',' + camera.position.y.toFixed(1) + ',' + camera.position.z.toFixed(1) + ' (' + sz.w + 'x' + sz.h + ')');
      set('dg-objects', String(sceneObjectCount));
      set('dg-assets', String(loadedAssets));
      set('dg-loop', contextLost ? 'HALTED' : (state.paused ? 'PAUSED' : 'RUNNING'));
      set('dg-error', lastLoadingError);
      set('dg-frametime', frameMs.toFixed(1) + ' ms (' + fps + ' FPS)');
    }

    function updateStandaloneHud(fps) {
      if (!isStandalone) return;
      const hudEl = document.getElementById('standalone-hud');
      if (hudEl) hudEl.style.display = state.viewMode === 'play' ? 'block' : 'none';
      const set = (id, v) => { const el = document.getElementById(id); if (el) el.textContent = v; };
      set('sh-district', (world.districtCoords[p.currentDistrict] && world.districtCoords[p.currentDistrict].name) || p.currentDistrict);
      set('sh-state', p.moveState + ' • ' + Math.round(Math.hypot(p.vx, p.vz)) + ' m/s');
      set('sh-fps', fps + ' FPS');
      set('sh-cp', state.gameMode === 'TRAINING' ? ('CP ' + p.cpIndex + '/' + world.trainingCheckpoints.length + ' • ' + p.courseTimer.toFixed(1) + 's') : 'Free Explore');
      set('sh-tip', p.tutorialPrompt);
    }

    function bindInputs() {
      global.addEventListener('resize', applyQualityAndResize);
      if (typeof ResizeObserver === 'function') {
        const ro = new ResizeObserver(function () { applyQualityAndResize(); });
        ro.observe(canvas);
        if (document.body) ro.observe(document.body);
      }

      global.addEventListener('keydown', (e) => {
        input.keys[e.code] = true;
        if (e.code === 'F3') { e.preventDefault(); toggleDiagnostics(); return; }
        if (state.viewMode !== 'play') return;
        if (e.code === 'Space') { e.preventDefault(); input.jumpQueued = true; }
        if (e.code === 'KeyE') {
          if (p.nearbyNpc && !findNearbyClimb() && !findNearbyVault()) greetNearbyNpc();
          else input.vaultQueued = true;
        }
        if (e.code === 'KeyG') greetNearbyNpc();
        if (e.code === 'KeyB') playEmote(state.customization.favoriteEmote || 'NAMASTE');
        if (e.code === 'KeyR' && state.gameMode === 'TRAINING') restartCourse();
      });
      global.addEventListener('keyup', (e) => { input.keys[e.code] = false; });

      canvas.addEventListener('wheel', (e) => {
        if (state.viewMode === 'preview') {
          e.preventDefault();
          zoomPreview(e.deltaY > 0 ? 0.28 : -0.28);
        }
      }, { passive: false });

      canvas.addEventListener('pointerdown', (e) => {
        input.dragging = true;
        input.dragPointerId = e.pointerId;
        input.lastX = e.clientX;
        input.lastY = e.clientY;
        try { canvas.setPointerCapture(e.pointerId); } catch (_) {}
      });
      canvas.addEventListener('pointermove', (e) => {
        if (!input.dragging && document.pointerLockElement !== canvas) return;
        let dx = 0, dy = 0;
        if (document.pointerLockElement === canvas) { dx = e.movementX || 0; dy = e.movementY || 0; }
        else if (e.pointerId === input.dragPointerId) {
          dx = e.clientX - input.lastX; dy = e.clientY - input.lastY;
          input.lastX = e.clientX; input.lastY = e.clientY;
        } else return;
        if (state.viewMode === 'preview') input.previewYawOffset += dx * 0.55;
        else if (state.viewMode === 'play') {
          const sign = state.invertY ? -1 : 1;
          p.camYaw -= dx * 0.28 * state.sensitivity;
          p.camPitch = Math.max(-10, Math.min(56, p.camPitch + dy * 0.20 * state.sensitivity * sign));
        }
      });
      const stopDrag = () => { input.dragging = false; input.dragPointerId = null; };
      canvas.addEventListener('pointerup', stopDrag);
      canvas.addEventListener('pointercancel', stopDrag);

      canvas.addEventListener('webglcontextlost', (e) => {
        e.preventDefault();
        contextLost = true;
        lastLoadingError = 'WebGL context lost — waiting for recovery';
        bridgeCall('onError', lastLoadingError);
      });
      canvas.addEventListener('webglcontextrestored', () => {
        contextLost = false;
        lastLoadingError = 'None (recovered)';
        applyQualityAndResize();
      });
    }

    function toggleDiagnostics(forceVal) {
      state.diagVisible = typeof forceVal === 'boolean' ? forceVal : !state.diagVisible;
      const el = document.getElementById('diag-panel');
      if (el) el.style.display = state.diagVisible ? 'block' : 'none';
    }

    let rafId = null;
    let lastTs = performance.now();
    let elapsed = 0;
    let frameCount = 0;
    let fpsAccum = 0;
    let currentFps = 0;
    let lastFrameMs = 16.7;
    let telemetryAccum = 0;

    let disposed = false;
    function tick(now) {
      if (disposed) return;
      rafId = requestAnimationFrame(tick);
      if (contextLost) return;
      try {
        const rawDt = (now - lastTs) / 1000;
        if (state.fpsLimit === 30 && rawDt < 0.031) return;
        const dt = Math.min(0.05, Math.max(0.001, rawDt));
        lastTs = now;
        lastFrameMs = rawDt * 1000;
        elapsed += dt;
        frameCount++;
        fpsAccum += rawDt;
        if (fpsAccum >= 0.45) {
          currentFps = Math.round(frameCount / fpsAccum);
          frameCount = 0;
          fpsAccum = 0;
        }

        if (state.viewMode === 'play' && !state.paused) {
          stepPhysics(dt);
          hero.root.position.set(p.x, p.y, p.z);
          hero.root.rotation.set(0, p.yaw * Math.PI / 180, 0);
          hero.animate(elapsed, p.moveState, Math.hypot(p.vx, p.vz), p.activeEmote, dt, Math.max(0, p.y - p.floorY));
        } else if (state.viewMode === 'preview') {
          hero.root.position.set(0, 0, 0);
          hero.root.rotation.set(0, 0, 0);
          hero.animate(elapsed, p.activeEmote ? 'EMOTE' : 'IDLE', 0, p.activeEmote, dt, 0);
          if (p.emoteTimer > 0) { p.emoteTimer -= dt; if (p.emoteTimer <= 0) p.activeEmote = null; }
        } else if (state.viewMode === 'menu') {
          hero.animate(elapsed, 'IDLE', 0, null, dt, 0);
        }

        world.updateWorld(
          dt, elapsed,
          state.viewMode === 'play' ? p : { x: -58, z: 22 },
          state.weatherMode, p.cpIndex,
          state.viewMode === 'play' && state.gameMode === 'TRAINING'
        );

        if (npcSystem) {
          p.nearbyNpc = npcSystem.update(dt, elapsed, p, state.viewMode === 'play');
        }

        updateCamera(elapsed, dt);
        renderer.render(scene, camera);

        telemetryAccum += dt;
        if (telemetryAccum >= 0.12) {
          telemetryAccum = 0;
          updateStandaloneHud(currentFps);
          updateDiagnostics(currentFps, lastFrameMs);
          if (state.viewMode === 'play') {
            bridgeCall('onTelemetry', {
              x: p.x, y: p.y, z: p.z, yawDeg: p.yaw,
              speed: Math.hypot(p.vx, p.vz), stamina: p.stamina,
              movementState: p.moveState, activeEmote: p.activeEmote,
              district: p.currentDistrict, cpIndex: p.cpIndex,
              totalCp: world.trainingCheckpoints.length,
              courseTimerSec: p.courseTimer,
              courseStarted: p.courseStarted,
              courseCompleted: p.courseCompleted,
              contextualAction: p.contextualAction,
              tutorialPrompt: p.tutorialPrompt,
              nearbyNpcRole: p.nearbyNpc ? p.nearbyNpc.role : null,
              nearbyNpcGreeting: p.nearbyNpc ? p.nearbyNpc.greeting : null,
              fps: currentFps, inWater: p.inWater, grounded: p.grounded,
              totalDistance: p.totalDistance, peakSpeed: p.peakSpeed,
              rendererLabel: VERSION_LABEL,
              isFallback: !!world.isFallback,
            });
          }
        }
      } catch (frameErr) {
        lastLoadingError = 'Frame error: ' + (frameErr && frameErr.message ? frameErr.message : frameErr);
      }
    }

    function dispose() {
      disposed = true;
      if (rafId !== null) {
        cancelAnimationFrame(rafId);
        rafId = null;
      }
      try {
        if (npcSystem && typeof npcSystem.dispose === 'function') npcSystem.dispose();
        scene.traverse(function (obj) {
          if (obj.geometry && typeof obj.geometry.dispose === 'function') obj.geometry.dispose();
          if (obj.material) {
            const mats = Array.isArray(obj.material) ? obj.material : [obj.material];
            for (let i = 0; i < mats.length; i++) {
              const m = mats[i];
              if (m.map && m.map.dispose) m.map.dispose();
              if (m.bumpMap && m.bumpMap.dispose) m.bumpMap.dispose();
              if (m.dispose) m.dispose();
            }
          }
        });
        if (renderer && renderer.dispose) renderer.dispose();
        const loseExt = gl && gl.getExtension ? gl.getExtension('WEBGL_lose_context') : null;
        if (loseExt && loseExt.loseContext) loseExt.loseContext();
      } catch (_) {}
      global.__BHARAT_ENGINE_ACTIVE__ = false;
    }

    const api = {
      version: VERSION_LABEL,
      setView: setViewMode,
      applyState: function (jsonOrObj) {
        const s = typeof jsonOrObj === 'string' ? JSON.parse(jsonOrObj) : jsonOrObj;
        if (!s) return;
        const prevPreset = state.preset, prevRes = state.resScale;
        const prevWeather = state.weatherMode, prevTod = state.timeOfDay;
        if (s.preset) state.preset = s.preset;
        if (typeof s.resScale === 'number') state.resScale = s.resScale;
        if (typeof s.fpsLimit === 'number') state.fpsLimit = s.fpsLimit;
        if (s.weatherMode) state.weatherMode = s.weatherMode;
        if (typeof s.timeOfDay === 'number') state.timeOfDay = s.timeOfDay;
        if (typeof s.sensitivity === 'number') state.sensitivity = s.sensitivity;
        if (typeof s.invertY === 'boolean') state.invertY = s.invertY;
        if (typeof s.showFps === 'boolean') state.showFps = s.showFps;
        if (typeof s.showTips === 'boolean') state.showTips = s.showTips;
        if (typeof s.crowdDensity === 'number') {
          state.crowdDensity = Math.max(0, Math.min(3, Math.round(s.crowdDensity)));
          if (npcSystem) npcSystem.setDensity(state.crowdDensity);
        }
        if (s.outfit || s.accentColor || s.headgear || s.favoriteEmote) {
          state.customization = Object.assign({}, state.customization, {
            outfit: s.outfit || state.customization.outfit,
            accentColor: s.accentColor || state.customization.accentColor,
            headgear: s.headgear || state.customization.headgear,
            favoriteEmote: s.favoriteEmote || state.customization.favoriteEmote,
          });
          hero.applyCustomization(state.customization);
        }
        if (prevPreset !== state.preset || Math.abs(prevRes - state.resScale) > 0.01) applyQualityAndResize();
        else if (prevWeather !== state.weatherMode || Math.abs(prevTod - state.timeOfDay) > 0.25) applyEnvironmentLighting();
      },
      setPaused: function (flag) { state.paused = !!flag; },
      setInput: function (mx, my, sprint, crouch) {
        input.nativeX = Number(mx) || 0;
        input.nativeY = Number(my) || 0;
        if (typeof sprint === 'boolean') input.nativeSprint = sprint;
        if (typeof crouch === 'boolean') input.nativeCrouch = crouch;
      },
      orbit: function (dx, dy) {
        if (state.viewMode === 'preview') input.previewYawOffset += (Number(dx) || 0) * 0.55;
        else {
          const sign = state.invertY ? -1 : 1;
          p.camYaw -= (Number(dx) || 0) * 0.25 * state.sensitivity;
          p.camPitch = Math.max(-10, Math.min(56, p.camPitch + (Number(dy) || 0) * 0.18 * state.sensitivity * sign));
        }
      },
      zoomPreview: zoomPreview,
      greet: greetNearbyNpc,
      jump: function () { input.jumpQueued = true; },
      vault: function () {
        if (p.nearbyNpc && !findNearbyClimb() && !findNearbyVault()) greetNearbyNpc();
        else input.vaultQueued = true;
      },
      playEmote: playEmote,
      restartCourse: restartCourse,
      teleport: teleportToDistrict,
      setWeather: function (mode) { state.weatherMode = mode; applyEnvironmentLighting(); },
      setQuality: function (preset) { state.preset = preset; applyQualityAndResize(); },
      setCrowdDensity: function (level) {
        state.crowdDensity = Math.max(0, Math.min(3, Math.round(Number(level) || 0)));
        if (npcSystem) npcSystem.setDensity(state.crowdDensity);
      },
      toggleDiagnostics: toggleDiagnostics,
      dispose: dispose,
      getDiagnostics: function () {
        const sz = getViewportSize();
        return {
          version: VERSION_LABEL,
          renderer: rendererTier,
          webgl: contextLost ? 'LOST' : (isWebGL2 ? 'WebGL2' : 'WebGL1'),
          scene: state.viewMode,
          district: p.currentDistrict,
          width: sz.w, height: sz.h,
          objects: sceneObjectCount,
          assets: loadedAssets,
          npcsActive: npcSystem ? npcSystem.getActiveCount() : 0,
          isFallback: !!world.isFallback,
          error: lastLoadingError,
        };
      },
    };

    bindInputs();
    applyQualityAndResize();
    hero.applyCustomization(state.customization);

    const params = new URLSearchParams(global.location.search || '');
    const startMode = params.get('mode') || (isStandalone ? 'play' : 'menu');
    const startGameMode = params.get('gameMode') || 'EXPLORATION';
    const startDistrict = params.get('district') || 'BANARAS';
    setViewMode(startMode, startGameMode, startDistrict);
    updateDiagnostics(0, 0);

    // Synchronous first-frame verification render before firing onReady
    if (!contextLost) renderer.render(scene, camera);

    global.BharatGame = api;
    bridgeCall('onReady', VERSION_LABEL);
    if (rafId === null) rafId = requestAnimationFrame(tick);
    return api;
  }

  function safeStart() {
    try {
      createEngine();
    } catch (err) {
      showFatalError('Startup exception: ' + (err && err.stack ? err.message : err));
    }
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', safeStart);
  } else {
    safeStart();
  }
})(window);
