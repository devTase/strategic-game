package org.hsh.games.aoe.web;

import java.util.List;

/**
 * The words that an agent can write in the JSON mode. An order has the same parts as the one of the page, which
 * {@link RealmGame} and the classes that it asks read.
 */
final class OrderList {
    static final List<String> COMMANDS = """
            state: the town in short
            wait <seconds>: time moves only with this, 1 to 3600 seconds of the game. Gives the state and the news
            day: the next day begins, with a new gift and new tasks
            near <kind> [x y]: the nearest known TREE, BERRIES, GOLD, STONE, CHEST, FISH and so on, or visible units such as DEER
            place <STRUCTURE> [x y]: the nearest place where this building can stand
            view [path]: all data of the page, such as view story or view rules.structures.HOUSE. The names in the orders are in view rules
            orders: this list""".lines().toList();

    static final List<String> ORDERS = """
            move <x> <y> <units>
            march <x> <y> <units>: fight each enemy on the way
            stop <units>
            attack <unit or site> <units>
            escort <unit> <units>
            gather <node or farm> <units>
            build <STRUCTURE> <x> <y> <units>
            wall <x> <y> <x> <y> <units> [WALL or SPIKES]
            help <site> <units>: complete a building
            deliver <site> <units>
            enter <site> <units>: guard a tower, a wall of stone, a gate or the castle. A group goes along the wall
            leave <site> <unit or 0 or -1>: 0 for all guards, -1 for everybody on all walls
            remove <unit or site>
            train <site> <KIND>
            drill <site> <KIND> <count>: 10, 100 or 1000 soldiers for the castle
            callout <squad>: who is missing in the squad comes out of the castle
            goin <units>: into the castle
            man <site> <count>: soldiers from the castle go to a wall, a gate, a tower or the top of the castle
            cancel <site> <index>
            rally <site> <x> <y> <node or 0>
            improve <sites>: the next level
            advance <site>: the next age, in the town center
            research <site> <CRAFT>
            buy <STUFF>
            sell <STUFF>
            study <RESEARCH>
            unstudy
            autostudy <yes or no>: the university starts the cheapest research itself. It needs the Crown Pass
            autoraise <yes or no>: the town raises its cheapest building itself. It needs the Crown Pass
            buypass: starts the Crown Pass for 30 days with 400 gems, or renews it in its last 7 days
            buypack <BEGINNER or BUILDER or WAR>: a pack of the shop for gems
            buyload <STUFF> <CART or WAGON or CONVOY>: food, wood, gold or stone for gems
            buygems <HANDFUL or POUCH or CASKET or VAULT>: gems without a payment, only with --test-shop
            passgems: the gems of the days with the pass
            hire <site> <KIND>
            callguards <site>
            chest <normal or royal>
            summon <HERO>
            power <HERO>
            best [HERO]: the best things for one hero or all
            equip <HERO> <gear>
            takeoff <HERO> <SLOT>
            sellgear <gears>
            sellparts [PART]
            forge <SLOT> <RARITY>
            fuse <gears>
            reforge <gear>
            recycle <HEROES>
            introduce <name> <face>
            form <squad> [units]
            refill <squad>
            enlist <squad> <KIND> <count>
            appoint <squad> <HERO> <yes or no>
            pick <squad> <count>: the best squad
            send <squad> <offer>: on a mission
            recall <squad>
            explore <node> <units>: go into a dungeon
            door <index>
            cry
            climb
            hurry <pace>: 1, 2 or 4
            duel <town> <squad or 0> [HERO]
            blow
            shield
            yield
            gift
            claim <index>: the gems of a task of the day
            step <step>: a prize of the saga
            medal <MEDAL>
            listen <talk>
            decide <CHOICE> [HERO]: the answer to a tale
            map
            ward
            purchase <ware>
            renew
            hatch <egg>
            follow <BEAST> [HERO]
            lurk <out or home>
            lurkto <x> <y>
            route <site> <units>: trade with a friend
            seek <deal or 0> <units>
            board <ship> <units>
            land <x> <y> <ships>
            unload <ship> [units]
            propose <town> <WISH> [STUFF] [amount]
            answer <town> <yes or no>
            endpeace <town>
            give <town> <STUFF>
            arms <town> <boss>: ask for help against a boss
            boon <BOON>
            unleash
            raise <ARM>
            fill <battalion or 0>
            disband <battalion>
            lead <battalion> [HERO]
            declare <town or -1> <ODDS>
            withdraw
            deploy <battalion> <x> <y>
            begin
            tempo <pace>: 0, 1, 2 or 4
            drive <x> <y> <battalions>
            storm <battalion> <battalions>
            stance <WILL> <battalions>
            array <FORMATION> <battalions>
            inspire <battalion>
            conquer <town>
            plunder <town>
            release <town>
            govern <town> [HERO]
            defend <battle or guard>
            clan join <clan>
            clan found <name> <WEAVE> <EMBLEM> <colour> <colour>
            clan invite <town>
            clan quit
            clan ask <STUFF>
            clan aid <yes or no>
            clan level
            clan cheer
            clan heroes <HEROES>
            clan squad <squad>
            clan smite
            clan brace
            clan retreat
            plant <ORNAMENT> <x> <y>
            pave <ORNAMENT> <x> <y> <x> <y>: a way or a hedge in a line
            sweep - <x> <y> <x> <y>: takes ways and hedges away
            shift <piece> <x> <y>
            putaway <piece>: an ornament goes to the store
            tailor <ATTIRE>: buy clothes
            wear <HERO> [ATTIRE]
            fair prize <step>: a prize of the event of the week
            fair touch <toy> [part]
            fair wear [JUBILEE]
            fair close
            sea depart <squad> <barrels> <mark> <own or rent>
            sea steer <mark>
            sea choose <0 or 1>
            sea explore <place>
            sea engage
            sea act <HELM>
            sea back
            sea home
            sea trade <TRIBE>
            sea settle
            sea raise <colony> <HUT>
            sea giveup <colony>
            new [rivals] [LEVEL] [size] [FOLK]: a new game. The size is 1200 with 99 rivals, or 240 or 320 with 0 to 3
            widen: the town goes to a world
            levy <KIND>: 100 soldiers, only with --admin
            complete: all buildings, only with --admin""".lines().toList();

    private OrderList() {
    }
}
