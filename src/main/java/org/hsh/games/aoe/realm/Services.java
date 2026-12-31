package org.hsh.games.aoe.realm;

/** Executes the orders for the buildings that do something at once. */
record Services(Realm realm, Lord lord) {
    Reply execute(Order.Service order) {
        return switch (order) {
            case Order.Hire o -> Tavern.hire(realm, lord, own(o.site()), o.kind());
            case Order.CallGuards o -> Beacon.call(realm, lord, own(o.site()));
        };
    }

    private Site own(int id) {
        Site site = realm.sites.get(id);
        return site != null && site.owner == lord.id ? site : null;
    }
}
