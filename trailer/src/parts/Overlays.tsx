import { AbsoluteFill, Easing, Img, interpolate, staticFile, useCurrentFrame } from "remotion";
import { sans, serif } from "../fonts";
import { BAR } from "./Effects";

const GOLD = "#f2c46d";
const clamp = { extrapolateLeft: "clamp", extrapolateRight: "clamp" } as const;

function inOut(frame: number, frames: number, enter = 10, leave = 8, delay = 3) {
	const shown = interpolate(frame, [delay, delay + enter], [0, 1], { ...clamp, easing: Easing.bezier(0.16, 1, 0.3, 1) });
	const gone = interpolate(frame, [frames - leave, frames], [0, 1], { ...clamp, easing: Easing.in(Easing.quad) });
	return { shown, gone };
}

// A feature name in the lower left: a gold kicker over a big line, wiped in from the left.
export const Label: React.FC<{ kicker: string; text: string; icon?: string; frames: number }> = ({ kicker, text, icon, frames }) => {
	const frame = useCurrentFrame();
	const { shown, gone } = inOut(frame, frames);
	const line = interpolate(frame, [2, 14], [0, 90], { ...clamp, easing: Easing.out(Easing.cubic) });
	return (
		<AbsoluteFill style={{ pointerEvents: "none" }}>
			<div
				style={{
					position: "absolute",
					left: 110,
					bottom: BAR + 54,
					display: "flex",
					alignItems: "center",
					gap: 26,
					opacity: shown * (1 - gone),
					translate: `${(1 - shown) * -40 + gone * 24}px 0px`,
				}}
			>
				{icon ? (
					<Img src={staticFile(`art/${icon}`)} style={{ height: 96, imageRendering: "pixelated", filter: "drop-shadow(0 6px 18px rgba(0,0,0,0.7))" }} />
				) : null}
				<div>
					<div style={{ display: "flex", alignItems: "center", gap: 16 }}>
						<div style={{ width: line, height: 3, backgroundColor: GOLD }} />
						<div style={{ fontFamily: sans, fontWeight: 500, fontSize: 25, letterSpacing: "0.42em", color: GOLD, textTransform: "uppercase" }}>{kicker}</div>
					</div>
					<div
						style={{
							fontFamily: sans,
							fontWeight: 700,
							fontSize: 66,
							lineHeight: 1.05,
							color: "#ffffff",
							textTransform: "uppercase",
							letterSpacing: "0.04em",
							marginTop: 8,
							clipPath: `inset(0 ${(1 - shown) * 100}% 0 0)`,
							textShadow: "0 4px 24px rgba(0,0,0,0.85)",
						}}
					>
						{text}
					</div>
				</div>
			</div>
		</AbsoluteFill>
	);
};

// Story lines in the middle of the frame, one after another.
export const Lore: React.FC<{ lines: string[]; frames: number }> = ({ lines, frames }) => {
	const frame = useCurrentFrame();
	const gone = interpolate(frame, [frames - 10, frames], [0, 1], clamp);
	return (
		<AbsoluteFill style={{ justifyContent: "center", alignItems: "center", pointerEvents: "none" }}>
			<div style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 18, opacity: 1 - gone }}>
				{lines.map((text, i) => {
					const start = 4 + i * 16;
					const shown = interpolate(frame, [start, start + 18], [0, 1], { ...clamp, easing: Easing.bezier(0.16, 1, 0.3, 1) });
					return (
						<div
							key={i}
							style={{
								fontFamily: serif,
								fontWeight: 700,
								fontSize: i === 0 ? 54 : 46,
								color: "#efe6d4",
								letterSpacing: `${0.34 - shown * 0.12}em`,
								opacity: shown,
								filter: `blur(${(1 - shown) * 10}px)`,
								textTransform: "uppercase",
								textShadow: "0 0 30px rgba(255,190,110,0.25), 0 4px 20px rgba(0,0,0,0.9)",
								textAlign: "center",
							}}
						>
							{text}
						</div>
					);
				})}
			</div>
		</AbsoluteFill>
	);
};

export const BigWord: React.FC<{ text: string; frames: number }> = ({ text, frames }) => {
	const frame = useCurrentFrame();
	const shown = interpolate(frame, [0, 8], [0, 1], { ...clamp, easing: Easing.out(Easing.cubic) });
	const gone = interpolate(frame, [frames - 6, frames], [0, 1], clamp);
	const scale = interpolate(frame, [0, frames], [1.1, 1.0], { ...clamp, easing: Easing.out(Easing.quad) });
	return (
		<AbsoluteFill style={{ justifyContent: "center", alignItems: "center", pointerEvents: "none" }}>
			<div
				style={{
					fontFamily: serif,
					fontWeight: 900,
					fontSize: 100,
					color: "#fff6e6",
					letterSpacing: `${0.2 - shown * 0.06}em`,
					opacity: shown * (1 - gone),
					scale: String(scale),
					textAlign: "center",
					lineHeight: 1.05,
					textShadow: "0 0 50px rgba(255,180,90,0.35), 0 6px 30px rgba(0,0,0,0.9)",
					whiteSpace: "pre-line",
				}}
			>
				{text}
			</div>
		</AbsoluteFill>
	);
};

// Which copy this is and how true it still is to the real world: the fidelity counts down from 100.
export const CopyCard: React.FC<{ number: string; name: string; fidelity: number; frames: number }> = ({ number, name, fidelity, frames }) => {
	const frame = useCurrentFrame();
	const { shown, gone } = inOut(frame, frames, 10, 8, 2);
	const counted = Math.round(interpolate(frame, [4, 20], [100, fidelity], { ...clamp, easing: Easing.out(Easing.cubic) }));
	const fill = counted / 100;
	const bad = counted < 0;
	return (
		<AbsoluteFill style={{ pointerEvents: "none" }}>
			<div
				style={{
					position: "absolute",
					left: 110,
					bottom: BAR + 46,
					display: "flex",
					alignItems: "flex-end",
					gap: 30,
					opacity: shown * (1 - gone),
					translate: `${(1 - shown) * -36}px 0px`,
				}}
			>
				<div style={{ fontFamily: serif, fontWeight: 900, fontSize: 150, lineHeight: 0.8, color: "rgba(255,255,255,0.92)", textShadow: "0 6px 30px rgba(0,0,0,0.8)" }}>{number}</div>
				<div>
					<div style={{ fontFamily: sans, fontWeight: 500, fontSize: 24, letterSpacing: "0.42em", color: GOLD }}>COPY</div>
					<div style={{ fontFamily: sans, fontWeight: 700, fontSize: 70, lineHeight: 1, color: "white", textTransform: "uppercase", letterSpacing: "0.05em", textShadow: "0 4px 24px rgba(0,0,0,0.85)" }}>
						{name}
					</div>
					<div style={{ display: "flex", alignItems: "center", gap: 16, marginTop: 12 }}>
						<div style={{ fontFamily: sans, fontWeight: 500, fontSize: 22, letterSpacing: "0.3em", color: "rgba(255,255,255,0.75)" }}>FIDELITY</div>
						<div style={{ position: "relative", width: 300, height: 8, backgroundColor: "rgba(255,255,255,0.18)" }}>
							<div style={{ position: "absolute", left: 149, top: -5, width: 2, height: 18, backgroundColor: "rgba(255,255,255,0.7)" }} />
							<div
								style={{
									position: "absolute",
									top: 0,
									height: 8,
									left: bad ? 150 + fill * 150 : 150,
									width: Math.abs(fill) * 150,
									backgroundColor: bad ? "#d455ff" : "#5fe3c0",
									boxShadow: bad ? "0 0 14px #d455ff" : "0 0 14px #5fe3c0",
								}}
							/>
						</div>
						<div style={{ fontFamily: sans, fontWeight: 700, fontSize: 30, color: bad ? "#e9a8ff" : "#a8f5df", minWidth: 90 }}>{counted}%</div>
					</div>
				</div>
			</div>
		</AbsoluteFill>
	);
};
