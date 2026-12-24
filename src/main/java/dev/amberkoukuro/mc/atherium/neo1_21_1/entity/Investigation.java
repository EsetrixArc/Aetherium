package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

/**
 * The shared boss loop: notice signs, research, disrupt its influence, confront it.
 * Progress is stored per player as the counter "boss.&lt;id&gt;". TODO: give each boss real
 * world signs, research tasks and disruption objectives, and apply the chosen Ending.
 */
public enum Investigation {
    SIGNS, RESEARCH, DISRUPT, CONFRONT, ENDED;

    public enum Ending { BANISH, BIND, SERVE }
}
