"use client";

import * as React from "react";
import { Canvas, useFrame } from "@react-three/fiber";
import { ContactShadows, Environment, Lightformer } from "@react-three/drei";
import * as THREE from "three";

export interface HeadsetFinish {
  id: string;
  name: string;
  swatch: string;
  shell: string;
  cushion: string;
  metal: string;
  accent: string;
}

function createBandGeometry(
  points: THREE.Vector3[],
  radius: number,
  tubularSegments: number,
  radialSegments: number,
  scaleZ: number,
  scaleY = 1,
) {
  const curve = new THREE.CatmullRomCurve3(points);
  const geo = new THREE.TubeGeometry(curve, tubularSegments, radius, radialSegments, false);
  const pos = geo.attributes.position;
  for (let i = 0; i < pos.count; i++) {
    pos.setZ(i, pos.getZ(i) * scaleZ);
    if (scaleY !== 1) pos.setY(i, pos.getY(i));
  }
  geo.computeVertexNormals();
  return geo;
}

function HeadsetModel({ finish }: { finish: HeadsetFinish }) {
  const groupRef = React.useRef<THREE.Group>(null);
  const pointerRef = React.useRef({ x: 0, y: 0 });

  React.useEffect(() => {
    function handlePointerMove(event: PointerEvent) {
      const nx = (event.clientX / window.innerWidth) * 2 - 1;
      const ny = (event.clientY / window.innerHeight) * 2 - 1;
      pointerRef.current.x = THREE.MathUtils.clamp(nx, -1, 1);
      pointerRef.current.y = THREE.MathUtils.clamp(ny, -1, 1);
    }
    function handlePointerLeave() {
      pointerRef.current.x = 0;
      pointerRef.current.y = 0;
    }
    window.addEventListener("pointermove", handlePointerMove, { passive: true });
    window.addEventListener("pointerleave", handlePointerLeave);
    return () => {
      window.removeEventListener("pointermove", handlePointerMove);
      window.removeEventListener("pointerleave", handlePointerLeave);
    };
  }, []);

  const geometries = React.useMemo(() => {
    // Outer anodized headband arch
    const outerBand = createBandGeometry(
      [
        new THREE.Vector3(-1.02, 0.2, 0),
        new THREE.Vector3(-0.98, 0.72, 0),
        new THREE.Vector3(-0.62, 1.18, 0),
        new THREE.Vector3(0, 1.32, 0),
        new THREE.Vector3(0.62, 1.18, 0),
        new THREE.Vector3(0.98, 0.72, 0),
        new THREE.Vector3(1.02, 0.2, 0),
      ],
      0.068,
      72,
      20,
      2.35,
    );

    // Inner padded leather headband cushion
    const innerPad = createBandGeometry(
      [
        new THREE.Vector3(-0.74, 0.94, 0),
        new THREE.Vector3(-0.46, 1.13, 0),
        new THREE.Vector3(0, 1.2, 0),
        new THREE.Vector3(0.46, 1.13, 0),
        new THREE.Vector3(0.74, 0.94, 0),
      ],
      0.082,
      48,
      18,
      1.85,
    );

    // Sculpted outer dome earcup shell (ordered bottom-to-top so LatheGeometry normals face outward)
    const shellProfile = [
      new THREE.Vector2(0.46, -0.05),
      new THREE.Vector2(0.505, -0.08),
      new THREE.Vector2(0.565, -0.055),
      new THREE.Vector2(0.585, 0.0),
      new THREE.Vector2(0.57, 0.085),
      new THREE.Vector2(0.515, 0.155),
      new THREE.Vector2(0.41, 0.215),
      new THREE.Vector2(0.22, 0.246),
      new THREE.Vector2(0.002, 0.255),
    ];
    const cupShell = new THREE.LatheGeometry(shellProfile, 64);
    cupShell.computeVertexNormals();

    // Trim ring framing the acoustic outer plate (ordered bottom-to-top for outward normals)
    const trimProfile = [
      new THREE.Vector2(0.555, -0.035),
      new THREE.Vector2(0.594, -0.035),
      new THREE.Vector2(0.594, 0.01),
      new THREE.Vector2(0.555, 0.01),
    ];
    const trimRing = new THREE.LatheGeometry(trimProfile, 64);
    trimRing.computeVertexNormals();

    // Subtle recessed outer badge ring on backplate
    const backRing = new THREE.TorusGeometry(0.32, 0.012, 16, 64);

    // Plush ear cushion
    const cushion = new THREE.TorusGeometry(0.455, 0.145, 28, 64);

    // Dual U-yoke arms (in right-cup local coordinates, mirrored for left)
    const makeYoke = (side: 1 | -1) => {
      const front = new THREE.TubeGeometry(
        new THREE.CatmullRomCurve3([
          new THREE.Vector3(side * 1.02, 0.2, 0),
          new THREE.Vector3(side * 1.03, 0.04, 0.34),
          new THREE.Vector3(side * 0.99, -0.18, 0.515),
          new THREE.Vector3(side * 0.92, -0.36, 0.515),
        ]),
        28,
        0.032,
        14,
        false,
      );
      const back = new THREE.TubeGeometry(
        new THREE.CatmullRomCurve3([
          new THREE.Vector3(side * 1.02, 0.2, 0),
          new THREE.Vector3(side * 1.03, 0.04, -0.34),
          new THREE.Vector3(side * 0.99, -0.18, -0.515),
          new THREE.Vector3(side * 0.92, -0.36, -0.515),
        ]),
        28,
        0.032,
        14,
        false,
      );
      return { front, back };
    };

    const leftYoke = makeYoke(-1);
    const rightYoke = makeYoke(1);

    return {
      outerBand,
      innerPad,
      cupShell,
      trimRing,
      backRing,
      cushion,
      leftYoke,
      rightYoke,
    };
  }, []);

  React.useEffect(() => {
    return () => {
      geometries.outerBand.dispose();
      geometries.innerPad.dispose();
      geometries.cupShell.dispose();
      geometries.trimRing.dispose();
      geometries.backRing.dispose();
      geometries.cushion.dispose();
      geometries.leftYoke.front.dispose();
      geometries.leftYoke.back.dispose();
      geometries.rightYoke.front.dispose();
      geometries.rightYoke.back.dispose();
    };
  }, [geometries]);

  useFrame((state, delta) => {
    if (!groupRef.current) return;
    const t = state.clock.elapsedTime;
    const k = Math.min(delta * 3.5, 1);
    const px = pointerRef.current.x;
    const py = pointerRef.current.y;

    const targetX = px * 0.1;
    const targetY = -0.16 + Math.sin(t * 1.15) * 0.08 - py * 0.05;
    const targetRotX = 0.05 + py * 0.085 + Math.sin(t * 0.65) * 0.03;
    const targetRotY = -0.44 + px * 0.22 + Math.sin(t * 0.38) * 0.15;
    const targetRotZ = -px * 0.025;

    groupRef.current.position.x = THREE.MathUtils.lerp(groupRef.current.position.x, targetX, k);
    groupRef.current.position.y = THREE.MathUtils.lerp(groupRef.current.position.y, targetY, k);
    groupRef.current.rotation.x = THREE.MathUtils.lerp(groupRef.current.rotation.x, targetRotX, k);
    groupRef.current.rotation.y = THREE.MathUtils.lerp(groupRef.current.rotation.y, targetRotY, k);
    groupRef.current.rotation.z = THREE.MathUtils.lerp(groupRef.current.rotation.z, targetRotZ, k);
  });

  const renderEarcup = (side: 1 | -1) => {
    const isRight = side === 1;
    const rotZ = side === 1 ? -Math.PI / 2 : Math.PI / 2;

    return (
      <group
        position={[side * 0.85, -0.36, 0]}
        rotation={[0, 0, -side * 0.1]}
      >
        {/* Oval scale applied consistently to cup assembly (Y height, Z width) */}
        <group scale={[1, 1.07, 0.88]}>
          {/* Outer anodized shell */}
          <mesh
            geometry={geometries.cupShell}
            rotation={[0, 0, rotZ]}
            castShadow
            receiveShadow
          >
            <meshPhysicalMaterial
              color={finish.shell}
              metalness={0.78}
              roughness={0.2}
              clearcoat={0.9}
              clearcoatRoughness={0.14}
              side={THREE.DoubleSide}
            />
          </mesh>

          {/* Machined metal trim ring */}
          <mesh geometry={geometries.trimRing} rotation={[0, 0, rotZ]} castShadow>
            <meshStandardMaterial
              color={finish.metal}
              metalness={0.92}
              roughness={0.18}
              side={THREE.DoubleSide}
            />
          </mesh>

          {/* Recessed acoustic accent ring on backplate */}
          <mesh
            geometry={geometries.backRing}
            position={[side * 0.228, 0, 0]}
            rotation={[0, Math.PI / 2, 0]}
          >
            <meshStandardMaterial
              color={finish.accent}
              metalness={0.88}
              roughness={0.26}
            />
          </mesh>

          {/* Plush leather ear cushion */}
          <mesh
            geometry={geometries.cushion}
            position={[-side * 0.145, 0, 0]}
            rotation={[0, Math.PI / 2, 0]}
            castShadow
            receiveShadow
          >
            <meshStandardMaterial
              color={finish.cushion}
              roughness={0.82}
              metalness={0.04}
            />
          </mesh>

          {/* Inner driver mesh */}
          <mesh
            position={[-side * 0.085, 0, 0]}
            rotation={[0, 0, rotZ]}
          >
            <cylinderGeometry args={[0.42, 0.42, 0.04, 48]} />
            <meshStandardMaterial
              color="#0d1012"
              roughness={0.92}
              metalness={0.08}
            />
          </mesh>

          {/* Inner acoustic cloth divider */}
          <mesh
            position={[-side * 0.11, 0, 0]}
            rotation={[0, 0, rotZ]}
          >
            <cylinderGeometry args={[0.29, 0.29, 0.015, 36]} />
            <meshStandardMaterial
              color={finish.accent}
              roughness={0.88}
              metalness={0.1}
              transparent
              opacity={0.22}
            />
          </mesh>
        </group>

        {/* Industrial controls on right earcup */}
        {isRight ? (
          <group>
            {/* Digital crown */}
            <mesh position={[0.1, 0.5, 0.27]} rotation={[0.45, 0, 0.25]} castShadow>
              <cylinderGeometry args={[0.072, 0.072, 0.064, 28]} />
              <meshStandardMaterial color={finish.metal} metalness={0.95} roughness={0.18} />
            </mesh>
            {/* ANC mode button */}
            <mesh position={[0.09, 0.51, -0.2]} rotation={[-0.35, 0, 0.22]}>
              <boxGeometry args={[0.042, 0.032, 0.11]} />
              <meshStandardMaterial color={finish.metal} metalness={0.92} roughness={0.22} />
            </mesh>
            {/* Emissive status LED */}
            <mesh position={[0.04, -0.59, 0.09]}>
              <sphereGeometry args={[0.015, 12, 12]} />
              <meshStandardMaterial
                color="#34d399"
                emissive="#34d399"
                emissiveIntensity={2.6}
                toneMapped={false}
              />
            </mesh>
            {/* USB-C recess */}
            <mesh position={[0.04, -0.605, -0.02]}>
              <boxGeometry args={[0.035, 0.02, 0.08]} />
              <meshStandardMaterial color="#050708" roughness={0.8} metalness={0.2} />
            </mesh>
          </group>
        ) : null}
      </group>
    );
  };

  const renderHardwareSide = (side: 1 | -1) => {
    const yoke = side === 1 ? geometries.rightYoke : geometries.leftYoke;
    return (
      <group>
        {/* Slider collar connecting headband to yoke */}
        <mesh position={[side * 1.02, 0.21, 0]} rotation={[0, 0, -side * 0.08]} castShadow>
          <cylinderGeometry args={[0.088, 0.082, 0.16, 28]} />
          <meshStandardMaterial color={finish.metal} metalness={0.94} roughness={0.18} />
        </mesh>

        {/* End cap ring */}
        <mesh position={[side * 1.02, 0.285, 0]} rotation={[0, 0, -side * 0.08]}>
          <cylinderGeometry args={[0.096, 0.096, 0.024, 28]} />
          <meshStandardMaterial color={finish.accent} metalness={0.9} roughness={0.25} />
        </mesh>

        {/* Dual U-yoke arms */}
        <mesh geometry={yoke.front} castShadow>
          <meshStandardMaterial color={finish.metal} metalness={0.92} roughness={0.22} />
        </mesh>
        <mesh geometry={yoke.back} castShadow>
          <meshStandardMaterial color={finish.metal} metalness={0.92} roughness={0.22} />
        </mesh>

        {/* Pivot rivet caps */}
        <mesh position={[side * 0.915, -0.36, 0.515]} rotation={[Math.PI / 2, 0, 0]} castShadow>
          <cylinderGeometry args={[0.056, 0.056, 0.048, 24]} />
          <meshStandardMaterial color={finish.metal} metalness={0.95} roughness={0.18} />
        </mesh>
        <mesh position={[side * 0.915, -0.36, -0.515]} rotation={[Math.PI / 2, 0, 0]} castShadow>
          <cylinderGeometry args={[0.056, 0.056, 0.048, 24]} />
          <meshStandardMaterial color={finish.metal} metalness={0.95} roughness={0.18} />
        </mesh>
      </group>
    );
  };

  return (
    <group ref={groupRef} scale={0.94} position={[0, -0.16, 0]} rotation={[0.05, -0.44, 0]}>
      {/* Headband outer arch */}
      <mesh geometry={geometries.outerBand} castShadow receiveShadow>
        <meshPhysicalMaterial
          color={finish.metal}
          metalness={0.86}
          roughness={0.24}
          clearcoat={0.5}
          clearcoatRoughness={0.25}
        />
      </mesh>

      {/* Headband inner padded cushion */}
      <mesh geometry={geometries.innerPad} castShadow receiveShadow>
        <meshStandardMaterial color={finish.cushion} roughness={0.86} metalness={0.04} />
      </mesh>

      {renderHardwareSide(-1)}
      {renderHardwareSide(1)}
      {renderEarcup(-1)}
      {renderEarcup(1)}
    </group>
  );
}

export default function HeadsetScene({ finish }: { finish: HeadsetFinish }) {
  return (
    <Canvas
      dpr={[1, 2]}
      shadows
      camera={{ position: [0.45, 0.25, 4.95], fov: 34 }}
      gl={{
        antialias: true,
        alpha: true,
        toneMapping: THREE.ACESFilmicToneMapping,
        toneMappingExposure: 1.18,
      }}
      style={{ background: "transparent" }}
    >
      <ambientLight intensity={0.45} />
      <directionalLight
        position={[3.5, 4.5, 4]}
        intensity={2.2}
        color="#ffffff"
        castShadow
        shadow-mapSize={[1024, 1024]}
      />
      <directionalLight position={[-4, 1.5, -2]} intensity={0.95} color="#f1f5f9" />
      <pointLight position={[0, -2.2, 2.5]} intensity={0.45} color="#34d399" distance={8} />

      <Environment resolution={256} frames={1}>
        {/* Large overhead softbox */}
        <Lightformer
          form="rect"
          intensity={3.0}
          position={[0, 4.5, 1.5]}
          rotation={[Math.PI / 2.2, 0, 0]}
          scale={[10, 3.2, 1]}
          color="#ffffff"
        />
        {/* Left cool-white rim strip */}
        <Lightformer
          form="rect"
          intensity={2.4}
          position={[-5, 1.2, 2]}
          rotation={[0, Math.PI / 2.2, 0]}
          scale={[4, 6, 1]}
          color="#f1f5f9"
        />
        {/* Right subtle soft rim */}
        <Lightformer
          form="rect"
          intensity={1.6}
          position={[5, 0.8, -1.5]}
          rotation={[0, -Math.PI / 1.8, 0]}
          scale={[4.5, 5, 1]}
          color="#d1fae5"
        />
        {/* Soft front fill */}
        <Lightformer
          form="circle"
          intensity={1.1}
          position={[0, 0.5, 5]}
          scale={5}
          color="#f8fafc"
        />
      </Environment>

      <HeadsetModel finish={finish} />

      <ContactShadows
        position={[0, -1.52, 0]}
        opacity={0.35}
        scale={5.5}
        blur={2.8}
        far={3.2}
        color="#000000"
      />
    </Canvas>
  );
}
