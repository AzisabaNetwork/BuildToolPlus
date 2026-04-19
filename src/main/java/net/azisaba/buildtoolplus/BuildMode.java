package net.azisaba.buildtoolplus;

public enum BuildMode {

    LINE("直線"),
    SQUARE("正方形"),
    DIAGONAL("斜め"),
    AREA_PLACEMENT("範囲設置"),
    DEBUG_STICK("デバッグ棒"),
    AREA_SELECT("範囲選択(整列)"),
    AREA_DELETE("範囲削除");

    private final String name;

    BuildMode(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public BuildMode next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
