import { AbsoluteFill, Easing, interpolate, random, useCurrentFrame } from "remotion";

// 2.35:1 inside 16:9.
export const BAR = 132;

export const Letterbox: React.FC = () => {
	return (
		<AbsoluteFill style={{ pointerEvents: "none" }}>
			<div style={{ position: "absolute", left: 0, right: 0, top: 0, height: BAR, backgroundColor: "black" }} />
			<div style={{ position: "absolute", left: 0, right: 0, bottom: 0, height: BAR, backgroundColor: "black" }} />
		</AbsoluteFill>
	);
};

// Film grain: fresh noise every other frame, laid over everything at low strength.
export const Grain: React.FC = () => {
	const frame = useCurrentFrame();
	const seed = Math.floor(frame / 2) % 24;
	return (
		<AbsoluteFill style={{ pointerEvents: "none", mixBlendMode: "overlay", opacity: 0.16 }}>
			<svg width="1920" height="1080">
				<filter id={`grain${seed}`}>
					<feTurbulence type="fractalNoise" baseFrequency="0.85" numOctaves={2} seed={seed} stitchTiles="stitch" />
					<feColorMatrix type="saturate" values="0" />
				</filter>
				<rect width="1920" height="1080" filter={`url(#grain${seed})`} />
			</svg>
		</AbsoluteFill>
	);
};

// How a clip comes in: a white flash, a dip from black, or nothing.
export const Transition: React.FC<{ kind: string }> = ({ kind }) => {
	const frame = useCurrentFrame();
	if (kind === "flash") {
		const opacity = interpolate(frame, [0, 6], [0.95, 0], { extrapolateRight: "clamp", easing: Easing.out(Easing.quad) });
		return <AbsoluteFill style={{ backgroundColor: "#fff8ec", opacity, pointerEvents: "none" }} />;
	}
	if (kind === "fade" || kind === "dip") {
		const opacity = interpolate(frame, [0, kind === "fade" ? 18 : 8], [1, 0], { extrapolateRight: "clamp" });
		return <AbsoluteFill style={{ backgroundColor: "black", opacity, pointerEvents: "none" }} />;
	}
	return null;
};

// A broken-copy look: the colour channels slip apart and rows of the picture tear sideways.
export const GlitchFilter: React.FC<{ id: string; split: number; tear: number }> = ({ id, split, tear }) => {
	const frame = useCurrentFrame();
	return (
		<svg width="0" height="0" style={{ position: "absolute" }}>
			<filter id={id} x="-5%" y="0%" width="110%" height="100%" colorInterpolationFilters="sRGB">
				<feTurbulence type="fractalNoise" baseFrequency={`0.0008 ${0.06 + random(`t${frame}`) * 0.05}`} numOctaves={1} seed={frame % 97} result="noise" />
				<feDisplacementMap in="SourceGraphic" in2="noise" scale={tear} xChannelSelector="R" yChannelSelector="G" result="torn" />
				<feColorMatrix in="torn" type="matrix" values="1 0 0 0 0  0 0 0 0 0  0 0 0 0 0  0 0 0 1 0" result="red" />
				<feOffset in="red" dx={split} dy="0" result="redShift" />
				<feColorMatrix in="torn" type="matrix" values="0 0 0 0 0  0 1 0 0 0  0 0 0 0 0  0 0 0 1 0" result="green" />
				<feColorMatrix in="torn" type="matrix" values="0 0 0 0 0  0 0 0 0 0  0 0 1 0 0  0 0 0 1 0" result="blue" />
				<feOffset in="blue" dx={-split} dy="0" result="blueShift" />
				<feBlend in="redShift" in2="green" mode="screen" result="rg" />
				<feBlend in="rg" in2="blueShift" mode="screen" />
			</filter>
		</svg>
	);
};
