import { AbsoluteFill, Easing, Img, interpolate, staticFile, useCurrentFrame, useVideoConfig } from "remotion";
import { Video } from "@remotion/media";
import { Clip } from "../types";

// The game's own screens, which were filmed at window size, shown as a lit panel floating over a blur of themselves.
export const UiPanel: React.FC<{ clip: Clip; frames: number }> = ({ clip, frames }) => {
	const frame = useCurrentFrame();
	const { fps } = useVideoConfig();
	const video = clip.shot!.endsWith(".mp4");
	const src = staticFile(video ? `footage/${clip.shot}` : `ui/${clip.shot}.png`);
	const enter = interpolate(frame, [0, 9], [0, 1], { extrapolateRight: "clamp", easing: Easing.bezier(0.16, 1, 0.3, 1) });
	const drift = interpolate(frame, [0, frames], [0, 1], { extrapolateRight: "clamp" });
	const media = (style: React.CSSProperties) =>
		video ? (
			<Video src={src} muted trimBefore={Math.round((clip.trim ?? 0) * fps)} playbackRate={clip.rate ?? 1} style={style} />
		) : (
			<Img src={src} style={{ ...style, imageRendering: "pixelated" }} />
		);
	return (
		<AbsoluteFill style={{ perspective: 1800, overflow: "hidden" }}>
			<AbsoluteFill style={{ filter: "blur(26px) brightness(0.35) saturate(1.3)", scale: "1.15" }}>{media({ width: "100%", height: "100%", objectFit: "cover" })}</AbsoluteFill>
			<AbsoluteFill style={{ background: "radial-gradient(ellipse at center, rgba(0,0,0,0) 40%, rgba(0,0,0,0.7) 100%)" }} />
			<AbsoluteFill style={{ justifyContent: "center", alignItems: "center" }}>
				<div
					style={{
						width: 1290,
						height: 726,
						rotate: `y ${interpolate(drift, [0, 1], [7, -5]) + (1 - enter) * 14}deg`,
						scale: String(interpolate(drift, [0, 1], [0.97, 1.03]) * (0.9 + enter * 0.1)),
						opacity: 0.55 + enter * 0.45,
						boxShadow: "0 30px 90px rgba(0,0,0,0.85), 0 0 0 2px rgba(242,196,109,0.35)",
						borderRadius: 6,
						overflow: "hidden",
						translate: `0px ${-10}px`,
					}}
				>
					{media({ width: "100%", height: "100%", objectFit: "cover" })}
				</div>
			</AbsoluteFill>
		</AbsoluteFill>
	);
};
