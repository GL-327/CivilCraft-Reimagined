import { AbsoluteFill, Easing, interpolate, useCurrentFrame } from "remotion";
import { Clip } from "../types";
import { sans, serif } from "../fonts";
import { Footage } from "./Footage";

const clamp = { extrapolateLeft: "clamp", extrapolateRight: "clamp" } as const;
const ease = Easing.bezier(0.16, 1, 0.3, 1);

const rise = (frame: number, start: number) => interpolate(frame, [start, start + 16], [0, 1], { ...clamp, easing: ease });

export const EndCard: React.FC<{ clip: Clip; index: number; frames: number; address: string }> = ({ clip, index, frames, address }) => {
	const frame = useCurrentFrame();
	const title = rise(frame, 2);
	const platforms = rise(frame, 16);
	const join = rise(frame, 28);
	const where = rise(frame, 40);
	const out = interpolate(frame, [frames - 20, frames], [0, 1], clamp);
	const pulse = 0.5 + 0.5 * Math.sin(frame / 7);
	return (
		<AbsoluteFill style={{ backgroundColor: "black" }}>
			{clip.shot ? (
				<AbsoluteFill style={{ filter: "blur(6px)" }}>
					<Footage clip={{ ...clip, grade: "end", dim: clip.dim ?? 0.5, glitch: 0 }} index={index} frames={frames} />
				</AbsoluteFill>
			) : null}
			<AbsoluteFill style={{ justifyContent: "center", alignItems: "center", flexDirection: "column", opacity: 1 - out }}>
				<div
					style={{
						fontFamily: serif,
						fontWeight: 900,
						fontSize: 118,
						color: "#efe4cf",
						letterSpacing: `${0.24 - title * 0.08}em`,
						opacity: title,
						paddingLeft: "0.16em",
						textShadow: "0 0 40px rgba(255,190,110,0.3), 0 8px 30px rgba(0,0,0,0.9)",
					}}
				>
					CIVILCRAFT
				</div>
				<div style={{ fontFamily: sans, fontWeight: 500, fontSize: 40, letterSpacing: "0.62em", color: "#f2c46d", opacity: title, marginTop: 6, paddingLeft: "0.62em" }}>
					REIMAGINED
				</div>
				<div
					style={{
						fontFamily: sans,
						fontWeight: 300,
						fontSize: 38,
						letterSpacing: "0.3em",
						color: "rgba(255,255,255,0.85)",
						marginTop: 54,
						opacity: platforms,
						translate: `0px ${(1 - platforms) * 18}px`,
						paddingLeft: "0.3em",
					}}
				>
					JAVA AND BEDROCK
				</div>
				<div
					style={{
						marginTop: 40,
						padding: "18px 64px",
						border: "2px solid #f2c46d",
						fontFamily: sans,
						fontWeight: 700,
						fontSize: 58,
						letterSpacing: "0.28em",
						paddingLeft: "calc(64px + 0.28em)",
						color: "white",
						opacity: join,
						scale: String(0.92 + join * 0.08),
						boxShadow: `0 0 ${20 + pulse * 30}px rgba(242,196,109,${0.25 + pulse * 0.25})`,
						backgroundColor: "rgba(242,196,109,0.08)",
					}}
				>
					JOIN NOW
				</div>
				<div
					style={{
						marginTop: 34,
						fontFamily: sans,
						fontWeight: 500,
						fontSize: 40,
						letterSpacing: "0.12em",
						color: "#ffffff",
						opacity: where,
						translate: `0px ${(1 - where) * 14}px`,
					}}
				>
					{address}
				</div>
			</AbsoluteFill>
		</AbsoluteFill>
	);
};
