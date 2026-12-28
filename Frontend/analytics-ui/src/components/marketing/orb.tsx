"use client";

import * as React from "react";
import { Canvas, useFrame } from "@react-three/fiber";
import * as THREE from "three";

function Knot() {
  const group = React.useRef<THREE.Group>(null);

  useFrame((state, delta) => {
    if (!group.current) return;
    const elapsed = state.clock.elapsedTime;
    group.current.rotation.y += delta * 0.16;
    group.current.rotation.x = Math.sin(elapsed * 0.2) * 0.18;
    group.current.rotation.z = window.scrollY * 0.00035;
  });

  return (
    <group ref={group} rotation={[0.2, 0.4, 0.1]}>
      <mesh castShadow>
        <torusKnotGeometry args={[1.02, 0.32, 256, 32, 2, 3]} />
        <meshStandardMaterial color="#b85c38" roughness={0.4} metalness={0.08} />
      </mesh>
      <mesh scale={1.14}>
        <torusKnotGeometry args={[1.02, 0.32, 128, 18, 2, 3]} />
        <meshBasicMaterial color="#0c0c0d" wireframe transparent opacity={0.1} />
      </mesh>
    </group>
  );
}

export default function OrbScene() {
  return (
    <Canvas
      dpr={[1, 1.6]}
      camera={{ position: [0, 0, 4.7], fov: 38 }}
      gl={{ antialias: true, alpha: true, powerPreference: "high-performance" }}
      style={{ background: "transparent" }}
    >
      <ambientLight intensity={0.85} />
      <directionalLight position={[3.5, 4, 3]} intensity={2.1} color="#fff6e8" />
      <directionalLight position={[-4, -2, 2]} intensity={0.7} color="#c99a3f" />
      <pointLight position={[0, -3, 2]} intensity={1.1} color="#67755f" />
      <Knot />
    </Canvas>
  );
}
