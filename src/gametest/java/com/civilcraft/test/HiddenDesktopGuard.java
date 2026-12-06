package com.civilcraft.test;

import java.util.Locale;

import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.win32.StdCallLibrary;
import com.sun.jna.win32.W32APIOptions;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

/**
 * Client tests open a real game window. On a Windows machine someone is working on, that window must
 * never land on their desktop, so the tests are started through tools/run-hidden.ps1, which puts the
 * whole process tree on a separate Win32 desktop. This check refuses to start the client anywhere else.
 * Run with -Pvisible to watch the tests on purpose.
 */
public class HiddenDesktopGuard implements PreLaunchEntrypoint {
	private static final int UOI_NAME = 2;

	private interface User32 extends StdCallLibrary {
		User32 INSTANCE = Native.load("user32", User32.class, W32APIOptions.UNICODE_OPTIONS);

		Pointer GetThreadDesktop(int threadId);

		boolean GetUserObjectInformation(Pointer handle, int index, char[] info, int lengthInBytes, IntByReference needed);
	}

	private interface Kernel32 extends StdCallLibrary {
		Kernel32 INSTANCE = Native.load("kernel32", Kernel32.class);

		int GetCurrentThreadId();
	}

	@Override
	public void onPreLaunch() {
		if (FabricLoader.getInstance().getEnvironmentType() != EnvType.CLIENT) return;
		if (Boolean.getBoolean("civilcraft.test.visible")) return;
		if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("windows")) return;

		String desktop;

		try {
			desktop = currentDesktop();
		} catch (Throwable t) {
			// Fail closed: if the desktop cannot be determined, assume it is the visible one.
			t.printStackTrace();
			desktop = "";
		}

		System.out.println("Test client starting on desktop '" + desktop + "'");

		if (desktop.isEmpty() || desktop.equalsIgnoreCase("Default")) {
			System.err.println("Refusing to open the test client on the interactive desktop ('" + desktop + "').");
			System.err.println("Start it with tools\\run-hidden.ps1, or pass -Pvisible to Gradle if you want to watch.");
			// halt, not an exception: a launch exception makes Fabric Loader pop up its own error window.
			Runtime.getRuntime().halt(3);
		}
	}

	private static String currentDesktop() {
		char[] name = new char[256];
		Pointer desktop = User32.INSTANCE.GetThreadDesktop(Kernel32.INSTANCE.GetCurrentThreadId());

		if (desktop == null || !User32.INSTANCE.GetUserObjectInformation(desktop, UOI_NAME, name, name.length * 2, new IntByReference())) {
			return "";
		}

		return Native.toString(name);
	}
}
