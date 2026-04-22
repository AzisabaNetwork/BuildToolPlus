package net.azisaba.buildtoolplus;

public final class BuildToolPreviewApi {
    public static final String CHANNEL = "buildtoolplus:preview";

    public static final int PROTOCOL_V1 = 1;
    public static final int PROTOCOL_V2 = 2;

    public static final byte CLIENT_HELLO = 0;
    public static final byte SERVER_STATE = 1;

    private BuildToolPreviewApi() {
    }
}

