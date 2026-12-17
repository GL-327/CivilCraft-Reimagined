import { AbsoluteFill, Easing, interpolate, random, staticFile, useCurrentFrame, useVideoConfig } from "remotion";
import { Video } from "@remotion/media";
import { Clip } from "../types";
import { GlitchFilter } from "./Effects";

const GRADES: Record<string, { filter: string; tint: string; tintOpacity: number }> = {
	neutral: { filter: "contrast(1.1) saturate(1.12)", tint: "linear-gradient(180deg, #1d3b52 0%, #000 55%, #6b3a12 100%)", tintOpacity: 0.18 },
	warm: { filter: "contrast(1.12) saturate(1.2) sepia(0.06)", tint: "linear-gradient(200deg, #ff9a3c 0%, #7a3b10 45%, #0f2d3f 100%)", tintOpacity: 0.28 },
	cold: { filter: "contrast(1.12) saturate(0.95) hue-rotate(-6deg)", tint: "linear-gradient(180deg, #2a5d84 0%, #0b1a2a 100%)", tintOpacity: 0.26 },
	night: { filter: "contrast(1.16) saturate(0.85) brightness(1.05)", tint: "linear-gradient(180deg, #1b2f6b 0%, #05070f 100%)", tintOpacity: 0.32 },
	copy: { filter: "contrast(1.18) saturate(1.08)", tint: "linear-gradient(160deg, #3fd1c2 0%, #12202a 50%, #6b2f7a 100%)", tintOpacity: 0.22 },
	end: { filter: "contrast(1.1) saturate(0.9) brightness(0.8)", tint: "linear-gradient(180deg, #000 0%, #2c1a08 100%)", tintOpacity: 0.3 },
};

export const Graded: React.FC<{ grade?: string; children: React.ReactNode }> = ({ grade, children }) => {
	const look = GRADES[grade ?? "neutral"] ?? GRADES.neutral;
	return (
		<AbsoluteFill>
			<AbsoluteFill style={{ filter: look.filter }}>{children}</AbsoluteFill>
			<AbsoluteFill style={{ background: look.tint, mixBlendMode: "soft-light", opacity: look.tintOpacity }} />
			<AbsoluteFill style={{ background: "radial-gradient(ellipse at center, rgba(0,0,0,0) 52%, rgba(0,0,0,0.62) 100%)" }} />
		</AbsoluteFill>
	);
};

export const Footage: React.FC<{ clip: Clip; index: number; frames: number }> = ({ clip, index, frames }) => {
	const frame = useCurrentFrame();
	const { fps } = useVideoConfig();
	const zoom = clip.zoom ?? [1.02, 1.08];
	const scale = interpolate(frame, [0, frames], zoom, { extrapolateLeft: "clamp", extrapolateRight: "clamp" });
	const whip = clip.in === "whip" ? interpolate(frame, [0, 7], [1, 0], { extrapolateRight: "clamp", easing: Easing.out(Easing.cubic) }) : 0;
	const base = clip.glitch ?? 0;
	const burstIn = clip.in === "glitch" ? interpolate(frame, [0, 9], [1, 0], { extrapolateRight: "clamp" }) : 0;
	// Deep copies stutter now and then on their own.
	const flicker = base > 0.35 && random(`f${index}-${Math.floor(frame / 3)}`) < base * 0.22 ? 0.7 : 0;
	const burst = Math.max(burstIn, flicker);
	const split = base * 5 + burst * 22;
	const tear = burst * 70;
	const id = `glitch${index}`;
	const dim = clip.dim ?? 0;
	return (
		<AbsoluteFill style={{ overflow: "hidden" }}>
			{split > 0.2 || tear > 0.5 ? <GlitchFilter id={id} split={split} tear={tear} /> : null}
			<Graded grade={clip.grade}>
				<AbsoluteFill
					style={{
						scale: String(scale + whip * 0.14),
						translate: `${whip * 90}px 0px`,
						filter: `${whip > 0.01 ? `blur(${whip * 16}px)` : ""} ${split > 0.2 || tear > 0.5 ? `url(#${id})` : ""}`.trim() || undefined,
					}}
				>
					<Video
						src={staticFile(`footage/${clip.shot}.mp4`)}
						trimBefore={Math.round((clip.trim ?? 0) * fps)}
						playbackRate={clip.rate ?? 1}
						muted
						style={{ width: "100%", height: "100%", objectFit: "cover" }}
					/>
				</AbsoluteFill>
			</Graded>
			{dim > 0 ? <AbsoluteFill style={{ backgroundColor: "black", opacity: dim }} /> : null}
		</AbsoluteFill>
	);
};
