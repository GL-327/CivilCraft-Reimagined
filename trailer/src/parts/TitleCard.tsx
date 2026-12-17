import { AbsoluteFill, Easing, interpolate, useCurrentFrame } from "remotion";
import { Clip } from "../types";
import { sans, serif } from "../fonts";
import { Footage } from "./Footage";

const clamp = { extrapolateLeft: "clamp", extrapolateRight: "clamp" } as const;

// The name, struck in over dark footage with a sweep of light across the letters.
export const TitleCard: React.FC<{ clip: Clip; index: number; frames: number }> = ({ clip, index, frames }) => {
	const frame = useCurrentFrame();
	const strike = interpolate(frame, [0, 10], [0, 1], { ...clamp, easing: Easing.out(Easing.cubic) });
	const sub = interpolate(frame, [12, 30], [0, 1], { ...clamp, easing: Easing.bezier(0.16, 1, 0.3, 1) });
	const sweep = interpolate(frame, [6, 40], [-30, 130], clamp);
	const gone = interpolate(frame, [frames - 10, frames], [0, 1], clamp);
	const rule = interpolate(frame, [8, 30], [0, 760], { ...clamp, easing: Easing.out(Easing.cubic) });
	return (
		<AbsoluteFill style={{ backgroundColor: "black" }}>
			{clip.shot ? <Footage clip={{ ...clip, dim: clip.dim ?? 0.55, glitch: 0 }} index={index} frames={frames} /> : null}
			<AbsoluteFill style={{ justifyContent: "center", alignItems: "center", opacity: 1 - gone }}>
				<div
					style={{
						fontFamily: serif,
						fontWeight: 900,
						fontSize: 168,
						letterSpacing: `${0.3 - strike * 0.16}em`,
						scale: String(1.18 - strike * 0.18),
						opacity: strike,
						color: "transparent",
						backgroundImage: `linear-gradient(100deg, #e9dcc3 0%, #e9dcc3 ${sweep - 12}%, #ffffff ${sweep}%, #e9dcc3 ${sweep + 12}%, #b9a585 100%)`,
						backgroundClip: "text",
						WebkitBackgroundClip: "text",
						filter: "drop-shadow(0 0 40px rgba(255,190,110,0.35)) drop-shadow(0 8px 30px rgba(0,0,0,0.9))",
						lineHeight: 1,
						paddingLeft: "0.14em",
					}}
				>
					CIVILCRAFT
				</div>
				<div style={{ width: rule, height: 2, background: "linear-gradient(90deg, transparent, #f2c46d, transparent)", marginTop: 26 }} />
				<div
					style={{
						fontFamily: sans,
						fontWeight: 500,
						fontSize: 46,
						letterSpacing: `${0.9 - sub * 0.3}em`,
						color: "#f2c46d",
						opacity: sub,
						marginTop: 22,
						paddingLeft: "0.6em",
					}}
				>
					REIMAGINED
				</div>
			</AbsoluteFill>
		</AbsoluteFill>
	);
};
