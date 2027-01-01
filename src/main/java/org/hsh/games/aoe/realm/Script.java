package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.hsh.games.aoe.realm.Speaker.*;

/** All words of the story. A line is the name of the speaker and what this one says. */
final class Script {
    private static final Map<Chapter, Map<Moment, List<Line>>> LINES = new EnumMap<>(Chapter.class);
    /** The two lines of chapter 6 that change with the map: with the black tower, and without it. */
    private static final Line TOWER = new Line(SNIP, "He buys his black thread from the demons of the tower. They do not give credit.");
    private static final Line CELLAR = new Line(SNIP, "He spins his black thread in a cellar below the wax. It smells of old kings.");

    private Script() {
    }

    /** What the people say at this moment. The list is empty if nobody speaks. */
    static List<Line> lines(Chapter chapter, Moment moment, boolean hasTower) {
        List<Line> lines = LINES.get(chapter).getOrDefault(moment, List.of());
        return hasTower ? lines : lines.stream().map(l -> l == TOWER ? CELLAR : l).toList();
    }

    private static void write(Chapter chapter, Moment moment, Line... lines) {
        LINES.computeIfAbsent(chapter, c -> new EnumMap<>(Moment.class)).put(moment, Arrays.asList(lines));
    }

    private static Line line(Speaker speaker, String text) {
        return new Line(speaker, text);
    }

    static {
        coldHearths();
        smoke();
        knight();
        candleLord();
        warmestPlace();
        waxTown();
        longDark();
        firstHearth();
    }

    private static void coldHearths() {
        Chapter c = Chapter.COLD_HEARTHS;
        write(c, Moment.START, line(OONA, "Three villages went dark last night, child. Keep your fire alive, or we are the fourth."),
                line(OONA, "A town is like soup: it needs wood below it. Bring in 500, and I tell you who took the fires."));
        write(c, Moment.SECOND, line(OONA, "Fire thieves do not like company. Give eight people a weapon and a bowl."));
        write(c, Moment.THIRD, line(OONA, "There is a cart on the road, and it smells of wax. Somebody sits in it and shouts."),
                line(SNIP, "Help! I am a prisoner, and only partly because of my own ideas!"));
        write(c, Moment.DONE, line(SNIP, "Thank you! I am Snip, I cut the threads of candles, and I stole nothing large."),
                line(SNIP, "My master takes the fire out of hearths. I have his plans, because I took them, sorry."));
        write(c, Moment.FOURTH, line(OONA, "A thief is like salt, child: one is too many, and there is never only one. Take five off the road."));
        write(c, Moment.BOSS, line(RUSK, "I am the great Captain Rusk! I sell fire, still warm and almost not stolen."),
                line(OONA, "That hat is larger than his courage, child. Go and bring our fire back."));
        write(c, Moment.FALL, line(RUSK, "Remember this day! I let you win."), line(OONA, "He ran away without his hat. We keep it, it is a good pot for soup."));
    }

    private static void smoke() {
        Chapter c = Chapter.SMOKE;
        write(c, Moment.START, line(SNIP, "He carries the fires away in candles. I know it, because I carried the box."),
                line(OONA, "Then we need a better town, child. Thin soup stops nobody."));
        write(c, Moment.SECOND, line(OONA, "A bow is good against people who run away with things. Build a place for archers."));
        write(c, Moment.THIRD, line(OONA, "Three beacons stand cold on the hills. Somebody must stand beside each one until it burns."),
                line(SNIP, "Ten seconds each. I know it, because I put them out."));
        write(c, Moment.DONE, line(SNIP, "All three burn! He can see them from his window, so now he knows where we live."));
        write(c, Moment.FOURTH, line(SNIP, "He hides wax in chests, and sometimes better things. I never looked in more than nine."));
        write(c, Moment.BOSS, line(DRIPSNOUT, "Hrrronk. Drip."), line(SNIP, "He made a boar from old candles. I gave it the teeth, sorry."),
                line(OONA, "Cold wax is hard, child. Hit it, and it becomes soft like butter in a pan."));
        write(c, Moment.FALL, line(DRIPSNOUT, "Hrrr, pfff."), line(SNIP, "It is only a puddle now. I will miss the teeth."));
    }

    private static void knight() {
        Chapter c = Chapter.KNIGHT;
        write(c, Moment.START, line(SNIP, "There is an old toll house on the road. A knight stands there and shouts numbers."),
                line(OONA, "She is the last knight of the king, and nobody told her that he is dead. Grow a little first, child."));
        write(c, Moment.SECOND, line(OONA, "She will look at your swords before she looks at you. Build a blacksmith."));
        write(c, Moment.THIRD, line(HESPER, "Halt: name, business and two coins. Also, fifteen thieves are behind you."),
                line(HESPER, "Three waves in three minutes. Stand here with me and count."));
        write(c, Moment.DONE, line(HESPER, "Fifteen of fifteen. The king is dead, you say, and nobody wrote to me?"));
        write(c, Moment.FOURTH, line(HESPER, "Your swords have nine faults. Improve three things, and I see six."));
        write(c, Moment.BOSS, line(GRABB, "Grabb take toll! One coin, two coin, many coin!"), line(HESPER, "An ogre who cannot count, on my road. This is personal."));
        write(c, Moment.FALL, line(GRABB, "How many hits was that? Grabb say two."), line(HESPER, "Seven thousand days, nine travellers, one ogre. I will come with you."));
    }

    private static void candleLord() {
        Chapter c = Chapter.CANDLE_LORD;
        write(c, Moment.START, line(RUSK, "I, Rusk, return with news! The hat stayed with you, for reasons of state."),
                line(RUSK, "I know where the wax leads. Bring a larger town, because he is almost as terrible as I am."));
        write(c, Moment.SECOND, line(HESPER, "A town without a castle is a picnic. Build one."));
        write(c, Moment.THIRD, line(RUSK, "There, a drop of wax! Follow it, and I guard you from far behind."));
        write(c, Moment.DONE, line(HESPER, "Four drops, all of them still warm. He has short legs and a heavy candle."));
        write(c, Moment.FOURTH, line(OONA, "He will come to look at us, child. Put stone between him and our soup."));
        write(c, Moment.BOSS, line(TALLOW, "What a warm little town. Thank you, I will take it with me."),
                line(OONA, "I know that voice. Go and stop him, child, and do not ask me now."));
        write(c, Moment.FALL, line(TALLOW, "You are very kind, but I must go. Thank you for the light."),
                line(SNIP, "He blew out his candle, and he is gone! I know that trick, I always held the curtain."));
    }

    private static void warmestPlace() {
        Chapter c = Chapter.WARMEST_PLACE;
        write(c, Moment.START, line(SNIP, "One flame ran away from him on four legs. He was very polite about it, so he was very angry."),
                line(OONA, "That is a hearth cat, child. She looks for the warmest place in the land."));
        write(c, Moment.SECOND, line(OONA, "Build a church. Cats and old women like a quiet roof."));
        write(c, Moment.THIRD, line(SNIP, "I see her! Go slowly, because she does not like boots, or me."));
        write(c, Moment.DONE, line(SOOT, "Mrrp."), line(SNIP, "She says that she likes you. Or that you stand on her tail."));
        write(c, Moment.FOURTH, line(HESPER, "The cat eats for three. Your squads must succeed in three missions, and bring fish."));
        write(c, Moment.BOSS, line(LAMPBLACK, "I smell a small warm light. Come to Mother."), line(SOOT, "Mrrrp!"),
                line(SNIP, "She says that the moth is beautiful. No, wait, she says that we must run."));
        write(c, Moment.FALL, line(LAMPBLACK, "So bright, so very bright."), line(SOOT, "Mrrp."), line(SNIP, "She says that she stays. She also says that I smell of wax."));
    }

    private static void waxTown() {
        Chapter c = Chapter.WAX_TOWN;
        write(c, Moment.START, line(RUSK, "There is a second town of yours over there! It is made of wax, and the bread is terrible."),
                line(SNIP, "My master tells all travellers that you are the thief. I painted the doors, sorry."));
        write(c, Moment.SECOND, line(HESPER, "The walls are wax, but the thieves are real. Build a siege workshop."));
        write(c, Moment.THIRD, line(HESPER, "Five houses, eight guards. Knock on each door until it falls."), TOWER);
        write(c, Moment.DONE, line(RUSK, "I was a spy in there for a week. They made me mayor."));
        write(c, Moment.FOURTH, line(HESPER, "Somebody in there learns to walk like you. Bring thirty soldiers who know the difference."));
        write(c, Moment.BOSS, line(REGENT, "I am you, but I do not melt. Not today."), line(HESPER, "Two guards, one false face. Your ears are better."));
        write(c, Moment.FALL, line(REGENT, "I do not feel well. Tell my people that I was, that you were, great."),
                line(RUSK, "As the last mayor of that town, I declare it a candle."));
    }

    private static void longDark() {
        Chapter c = Chapter.LONG_DARK;
        write(c, Moment.START, line(OONA, "I must tell you something, child. The Candle Lord is my brother Wendric, and I lit his first candle."),
                line(SNIP, "That is why nobody could say the word soup near him!"));
        write(c, Moment.SECOND, line(HESPER, "The road to the First Hearth is long. A town center of level 23 is enough, and 22 is not."));
        write(c, Moment.THIRD, line(OONA, "Come with me to the First Hearth. I am slow, but my knees know each stone."), line(HESPER, "I expect three attacks. Stay near her."));
        write(c, Moment.DONE, line(OONA, "Here it is, the First Hearth. It was never so cold."));
        write(c, Moment.FOURTH, line(HESPER, "They saw us go there. Sixty enemies down, and then we have quiet."));
        write(c, Moment.BOSS, line(LONG_THREAD, "Ssss. One end burns, and the other end is hungry."),
                line(SNIP, "The Long Thread! It is faster when it burns down, and I put the oil on it, sorry."));
        write(c, Moment.FALL, line(LONG_THREAD, "Ssss, out."), line(OONA, "He was a cold little boy, child. I gave him a candle, and I did not ask what he wanted next."));
    }

    private static void firstHearth() {
        Chapter c = Chapter.FIRST_HEARTH;
        write(c, Moment.START, line(OONA, "All the flames that he stole are in three great candles now. We bring them home, child."),
                line(RUSK, "I come too! Somebody must tell this story later, with more horses in it."));
        write(c, Moment.SECOND, line(HESPER, "Build the monument. He must see from far away that we stay."));
        write(c, Moment.THIRD, line(OONA, "I light the First Hearth again, and that needs five minutes. Keep them away from me."),
                line(HESPER, "Five waves, forty thieves. I count, you fight."));
        write(c, Moment.DONE, line(OONA, "It burns. Do you smell it, child, like bread and old friends?"));
        write(c, Moment.FOURTH, line(HESPER, "Next he comes himself, with all three candles. Have fifty soldiers ready."));
        write(c, Moment.BOSS, line(TALLOW, "Sister, you lit a fire without me. How polite, thank you."),
                line(SNIP, "Three candles, so he stands up again two times. I counted it with my fingers!"));
        write(c, Moment.FALL, line(TALLOW, "There is no candle left. I am so cold."), line(OONA, "Then sit down, Wendric. There is a place at the fire, and there is soup."),
                line(TALLOW, "It is warm here. Thank you."), line(SNIP, "All the hearths of the land burn again! And today I confess nothing."));
    }
}
