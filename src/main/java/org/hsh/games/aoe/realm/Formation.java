package org.hsh.games.aoe.realm;

/** How the blocks of a battalion stand. {@code depth} is the number of blocks in each row for one block behind another. */
public enum Formation {
    LINE("Line", "Wide. Good for everything", 2.5, 1, 1, 1, 1, 1),
    WEDGE("Wedge", "Hits 35% harder, frightens the enemy and walks faster. Arrows hurt it more", 1, 1.35, 1, 1.4, 1.15, 1.5),
    SHIELDS("Shield wall", "Takes 30% less damage and half of the arrows. Hits softer, is slow, and machines break it", 2, .75, .7, .45, .7, 1);

    public final String label;
    public final String text;
    final double width;
    final double hit;
    /** The part of a hit, and of an arrow, that comes through. */
    final double hurt;
    final double arrows;
    final double speed;
    /** The enemy loses so much more heart with each hit. */
    final double scare;

    Formation(String label, String text, double width, double hit, double hurt, double arrows, double speed, double scare) {
        this.label = label;
        this.text = text;
        this.width = width;
        this.hit = hit;
        this.hurt = hurt;
        this.arrows = arrows;
        this.speed = speed;
        this.scare = scare;
    }

    int columns(int blocks) {
        return Math.max(1, (int) Math.round(Math.sqrt(blocks * width)));
    }

    /** The place of a block, as rows behind the front and columns beside the middle. In a wedge each row has four blocks more than the one before. */
    double[] slot(int index, int blocks) {
        if (this == WEDGE) {
            int row = (int) ((Math.sqrt(1 + 8.0 * index) - 1) / 4);
            return new double[]{row, index - 2.0 * row * row - row - (2 * row + 1)};
        }
        int columns = columns(blocks);
        int row = index / columns;
        int inRow = Math.min(columns, blocks - row * columns);
        return new double[]{row, index % columns - (inRow - 1) / 2.0};
    }
}
