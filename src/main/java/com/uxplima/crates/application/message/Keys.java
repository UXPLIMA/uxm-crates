package com.uxplima.crates.application.message;

import com.uxplima.uxmlib.text.message.MessageKey;

public enum Keys implements MessageKey {
    ENVOY_DROP_FALLING("envoy.drop.falling", "<accent>Supply drops are falling. <subtext>Find them."),
    ENVOY_DROP_HALF("envoy.drop.half", "<subtext>Half of them are gone by now."),
    ENVOY_DROP_REACHED("envoy.drop.reached", "<accent>You reached a supply drop first."),
    ENVOY_DROP_GONE("envoy.drop.gone", "<subtext>The supply drops are gone."),
    PLACEHOLDER_NOBODY("placeholder.nobody", "Nobody"),
    PLACEHOLDER_NONE("placeholder.none", "-"),
    PLACEHOLDER_RESETS_DAYS("placeholder.resets.days", "<days>d <hours>h"),
    PLACEHOLDER_RESETS_HOURS("placeholder.resets.hours", "<hours>h <minutes>m"),
    PLACEHOLDER_RESETS_MINUTES("placeholder.resets.minutes", "<minutes>m"),
    USAGE("admin.usage", "<tag:'CRATES'> <body>Add <value>help<body> after this command to see everything it does."),
    VERSION("admin.version", "<tag:'CRATES'> <body>uxmCrates <value><version>"),
    RELOADED("admin.reloaded", "<tag:'CRATES'> <body>The configuration is loaded again, in <value><ms><body> ms."),
    DOCTOR_HEADER("admin.doctor.header", "<h:'How this plugin is'>"),
    DOCTOR_OK("admin.doctor.ok", "<good>ok<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WARN("admin.doctor.warn", "<warn>warn<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_FAIL("admin.doctor.fail", "<bad>fail<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WELL("admin.doctor.well", "<tag:'CRATES'> <body>Everything answered."),
    DOCTOR_UNWELL(
            "admin.doctor.unwell",
            "<etag:'ERROR'> <body>Something is wrong above. The console carries the whole of it."),
    DOCTOR_CHECK_STORAGE("admin.doctor.check.storage", "storage"),
    DOCTOR_CHECK_CONTENT("admin.doctor.check.content", "content"),
    DOCTOR_CHECK_CURRENCIES("admin.doctor.check.currencies", "currencies"),
    DOCTOR_CHECK_CLAIMS("admin.doctor.check.claims", "claims"),
    DOCTOR_CHECK_WINDOWS("admin.doctor.check.windows", "menus"),
    DOCTOR_CHECK_PLACEHOLDERS("admin.doctor.check.placeholders", "placeholders"),
    DOCTOR_CURRENCIES_NONE(
            "admin.doctor.currencies.none", "no economy plugin answered, so a file that names one is refused"),
    DOCTOR_CURRENCIES_NONE_MISSING(
            "admin.doctor.currencies.none-missing",
            "no economy plugin answered, so a file that names one is refused; not on this server: <missing>"),
    DOCTOR_CURRENCIES_FOUND("admin.doctor.currencies.found", "<found>"),
    DOCTOR_CURRENCIES_FOUND_MISSING("admin.doctor.currencies.found-missing", "<found>; not on this server: <missing>"),
    DOCTOR_STORAGE_ANSWERED("admin.doctor.storage.answered", "the database answered: <where>"),
    DOCTOR_STORAGE_SILENT(
            "admin.doctor.storage.silent", "the storage did not answer, so no crate, key or cooldown works"),
    DOCTOR_CONTENT_NONE("admin.doctor.content.none", "no crate was read, so nothing can be opened"),
    DOCTOR_CONTENT_READ("admin.doctor.content.read", "<read> crates read"),
    DOCTOR_CONTENT_REFUSED(
            "admin.doctor.content.refused", "<read> crates read, <problems> lines were refused; the console says why"),
    DOCTOR_CLAIMS_PRESENT("admin.doctor.claims.present", "a claim plugin answered"),
    DOCTOR_CLAIMS_ABSENT("admin.doctor.claims.absent", "no claim plugin is installed, so the land rules do nothing"),
    DOCTOR_WINDOWS_NONE("admin.doctor.windows.none", "no menu file was read, so no menu can open"),
    DOCTOR_WINDOWS_READ("admin.doctor.windows.read", "<count> read"),
    DOCTOR_PLACEHOLDERS_PUBLISHED("admin.doctor.placeholders.published", "published"),
    DOCTOR_PLACEHOLDERS_ABSENT(
            "admin.doctor.placeholders.absent",
            "PlaceholderAPI is not on this server, so our placeholders show nothing; the rest works"),
    RELOAD_FAILED("admin.reload-failed", "<etag:'ERROR'> <body>The reload failed. The console holds the reason."),
    PLAYER_ONLY("error.player-only", "<etag:'ERROR'> <body>Only a player can run this command."),
    PLAYER_UNKNOWN("error.unknown-player", "<etag:'ERROR'> <body>Nobody called <value><player><body> has played here."),
    LANGUAGE_CURRENT("language.current", "<tag:'CRATES'> <body>You read this in <value><language><body>."),
    LANGUAGE_CHOICES("language.choices", "<tag:'CRATES'> <body>You may read it in <value><languages><body>."),
    LANGUAGE_CHANGED("language.changed", "<tag:'CRATES'> <body>You now read this in <value><language><body>."),
    LANGUAGE_ALREADY("language.already", "<tag:'CRATES'> <body>You already read this in <value><language><body>."),
    LANGUAGE_RESET("language.reset", "<tag:'CRATES'> <body>You no longer have a language of your own."),
    LANGUAGE_SEPARATOR("language.separator", "<dim>, "),
    LANGUAGE_UNKNOWN(
            "language.unknown",
            "<etag:'ERROR'> <body>This server has no <value><input><body>. It has <value><languages><body>."),
    LANGUAGE_FORCED(
            "language.forced",
            "<etag:'ERROR'> <body>This server reads one language, and it is <value><language><body>."),
    LANGUAGE_SET_PLAYER(
            "language.set-player", "<tag:'CRATES'> <value><player><body> now reads <value><language><body>."),
    LANGUAGE_SET_PLAYER_AWAY(
            "language.set-player-away",
            "<tag:'CRATES'> <value><player><body> is away and reads <value><language><body> from their next join."),
    LANGUAGE_RESET_PLAYER(
            "language.reset-player", "<tag:'CRATES'> <value><player><body> no longer has a language of their own."),
    LANGUAGE_RESET_PLAYER_AWAY(
            "language.reset-player-away",
            "<tag:'CRATES'> <value><player><body> is away, and their language is cleared at their next join."),
    LANGUAGE_FORCED_ANYWAY(
            "language.forced-anyway",
            "<tag:'CRATES'> <body>It is kept, and everyone reads <value><language><body> while that is forced."),
    LANGUAGE_UNKNOWN_PLAYER(
            "language.unknown-player", "<etag:'ERROR'> <body>Nobody called <value><input><body> has played here."),
    COMMAND_NO_PERMISSION("command.no-permission", "<etag:'ERROR'> <body>You do not have permission to do that."),
    COMMAND_PLAYER_ONLY("command.player-only", "<etag:'ERROR'> <body>Only a player can run this command."),
    COMMAND_INVALID_VALUE(
            "command.invalid-value",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>."),
    COMMAND_INVALID_VALUE_WHY(
            "command.invalid-value-why",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>: <subtext><reason>"),
    COMMAND_NOT_ONE_OF(
            "command.not-one-of",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>. Try one of <value><allowed><body>."),
    COMMAND_INVALID_ARGUMENT("command.invalid-argument", "<etag:'ERROR'> <body><detail>"),
    COMMAND_BAD_ARGUMENT("command.bad-argument", "<etag:'ERROR'> <body>That argument is not valid."),
    COMMAND_INTERNAL_ERROR(
            "command.internal-error",
            "<etag:'ERROR'> <body>Something went wrong while running this command. The console holds the reason."),
    COMMAND_ON_COOLDOWN(
            "command.on-cooldown", "<etag:'ERROR'> <body>Wait <value><time><body> before you use this again."),
    COMMAND_USAGE_HEADER("command.usage-header", "<h:'Usage'>"),
    COMMAND_HELP_HEADER(
            "command.help-header", "<h:'Help'> <dim>/<value><command> <dim>(<value><page><dim>/<value><pages><dim>)"),
    COMMAND_HELP_ENTRY("command.help-entry", "<value>/<command><dim><arguments> • <subtext><description>"),
    COMMAND_HELP_ENTRY_BARE("command.help-entry-bare", "<value>/<command><dim><arguments>"),
    COMMAND_HELP_FILL_HINT("command.help-fill-hint", "<subtext>Click to write this command."),
    COMMAND_HELP_PAGE_HINT("command.help-page-hint", "<subtext>Page <value><page>"),
    COMMAND_HELP_PREVIOUS("command.help-previous", "<value>« previous"),
    COMMAND_HELP_NEXT("command.help-next", "<value>next »"),
    CRATE_UNKNOWN("crate.unknown", "<etag:'ERROR'> <body>There is no crate called <value><crate><body>."),
    OPEN_NO_KEY(
            "crate.no-key", "<etag:'ERROR'> <body>You need <value><amount><body> of <value><key><body> to open this."),
    OPEN_NO_PERMISSION("crate.no-permission", "<etag:'ERROR'> <body>This crate is not open to you."),
    OPEN_REQUIREMENTS("crate.requirements", "<etag:'ERROR'> <body>You do not meet what this crate asks for."),
    OPEN_CANNOT_PAY("crate.cannot-pay", "<etag:'ERROR'> <body>You cannot pay what this crate costs."),
    OPEN_WRONG_WORLD("open.wrong-world", "<etag:'ERROR'> <body>This crate does not open in this world."),

    OPEN_PROTECTED_LAND("crate.protected-land", "<etag:'ERROR'> <body>This crate stands on land that is not yours."),
    OPEN_ON_COOLDOWN("crate.on-cooldown", "<etag:'ERROR'> <body>Wait <value><time><body> before you open this again."),
    OPEN_ONCE_ONLY("crate.once-only", "<etag:'ERROR'> <body>This crate opens once, and you have opened it."),
    OPEN_NOTHING_TO_GIVE(
            "crate.nothing-to-give",
            "<etag:'ERROR'> <body>This crate has nothing left for you, so nothing was taken from you."),
    OPEN_WON("crate.won", "<tag:'CRATES'> <body>You won <value><reward><body>."),
    OPEN_ALREADY("crate.already-opening", "<etag:'ERROR'> <body>You are already opening a crate."),
    OPEN_FORCED("crate.forced", "<tag:'CRATES'> <body><value><player><body> opened <value><crate><body> with no key."),
    PREVIEW_TOO_FAST("crate.preview-too-fast", "<etag:'ERROR'> <body>Wait a moment before you open another window."),
    BROADCAST_WIN(
            "crate.broadcast",
            "<tag:'CRATES'> <body><value><player><body> won <value><reward><body> from <value><crate><body>."),
    PENDING_STORED(
            "pending.stored",
            "<tag:'CRATES'> <body>Your inventory was full, so <value><reward><body> is waiting for you."),
    PENDING_NONE("pending.none", "<tag:'CRATES'> <body>Nothing is waiting for you."),
    PENDING_CLAIMED("pending.claimed", "<tag:'CRATES'> <body>You took <value><reward><body>."),
    PENDING_NO_ROOM("pending.no-room", "<etag:'ERROR'> <body>Your inventory has no room, so it is still waiting."),
    PENDING_GONE("pending.gone", "<etag:'ERROR'> <body>That reward is no longer waiting."),
    PENDING_ON_JOIN("pending.on-join", "<tag:'CRATES'> <body><value><count><body> rewards are waiting for you."),
    KEY_UNKNOWN("key.unknown", "<etag:'ERROR'> <body>There is no key called <value><key><body>."),
    KEY_GIVEN(
            "key.given",
            "<tag:'CRATES'> <body>You gave <value><amount><body> of <value><key><body> to <value><player><body>."),
    KEY_TAKEN(
            "key.taken",
            "<tag:'CRATES'> <body>You took <value><amount><body> of <value><key><body> from <value><player><body>."),
    KEY_SET(
            "key.set",
            "<tag:'CRATES'> <body><value><player><body> now holds <value><amount><body> of <value><key><body>."),
    KEY_GIVE_ALL(
            "key.give-all",
            "<tag:'CRATES'> <body>You gave <value><amount><body> of <value><key><body> to <value><count><body> players."),
    KEY_RECEIVED("key.received", "<tag:'CRATES'> <body>You received <value><amount><body> of <value><key><body>."),

    KEY_GIVEN_ITEM(
            "key.given-item",
            "<tag:'CRATES'> <body>You gave <value><amount><body> of <value><key><body> to <value><player><body>, as items."),

    KEY_GIVEN_ITEM_PARTLY(
            "key.given-item-partly",
            "<tag:'CRATES'> <body><value><player><body> had room for some of them. <value><amount><body> are waiting to be collected."),
    KEY_SENT(
            "key.sent",
            "<tag:'CRATES'> <body>You sent <value><amount><body> of <value><key><body> to <value><player><body>."),

    KEY_SENT_TO_YOU(
            "key.sent-to-you",
            "<tag:'CRATES'> <body><value><player><body> sent you <value><amount><body> of <value><key><body>."),

    KEY_NOT_TRADEABLE("key.not-tradeable", "<etag:'ERROR'> <body><value><key><body> cannot be sent to another player."),

    KEY_SEND_YOURSELF("key.send-yourself", "<etag:'ERROR'> <body>You cannot send keys to yourself."),

    KEY_SEND_NONE("key.send-none", "<etag:'ERROR'> <body>You do not hold that many."),

    KEY_SEND_UNKNOWN_PLAYER(
            "key.send-unknown-player", "<etag:'ERROR'> <body>Nobody called <value><player><body> has played here."),

    KEY_NOT_ENOUGH("key.not-enough", "<etag:'ERROR'> <body><value><player><body> does not hold that many."),
    KEY_HELD_NONE("key.held-none", "<tag:'CRATES'> <body>You hold no keys."),
    LEDGER_HEADER("key.ledger-header", "<h:'Ledger'> <dim><value><player>"),
    WORD_MOVEMENT_GRANT("words.movement.grant", "granted"),
    WORD_MOVEMENT_SPEND("words.movement.spend", "spent"),
    WORD_MOVEMENT_TRANSFER("words.movement.transfer", "transferred"),
    WORD_MOVEMENT_RESET("words.movement.reset", "set to a number"),
    LEDGER_ROW(
            "key.ledger-row",
            "<dim><value><when> <body><value><movement> <value><amount> <dim>x <body><value><key> <dim>(<subtext><source><dim>)"),
    LEDGER_EMPTY("key.ledger-empty", "<tag:'CRATES'> <body>That player has moved no keys."),
    PLACE_DONE("place.done", "<tag:'CRATES'> <body><value><crate><body> now stands at <value><position><body>."),
    PLACE_NO_BLOCK("place.no-block", "<etag:'ERROR'> <body>Look at the block you want the crate on."),
    PLACE_PROTECTED("place.protected", "<etag:'ERROR'> <body>That block is on land that is not yours."),
    PLACE_REMOVED("place.removed", "<tag:'CRATES'> <body><value><crate><body> no longer stands there."),
    ENVOY_STARTED("envoy.started", "<tag:'CRATES'> <body>The envoy <value><envoy><body> is running."),
    ENVOY_STOPPED("envoy.stopped", "<tag:'CRATES'> <body>The envoy <value><envoy><body> is over."),
    ENVOY_UNKNOWN("envoy.unknown", "<etag:'ERROR'> <body>No file names the envoy <value><envoy><body>."),
    ENVOY_ALREADY_RUNNING(
            "envoy.already-running", "<etag:'ERROR'> <body>The envoy <value><envoy><body> is already running."),
    ENVOY_NOT_RUNNING("envoy.not-running", "<etag:'ERROR'> <body>The envoy <value><envoy><body> is not running."),
    ENVOY_LIST_HEADER("envoy.list-header", "<h:'Envoys'>"),
    ENVOY_LIST_ROW("envoy.list-row", "<dim><value><envoy> <body><value><state> <dim>(<subtext><next><dim>)"),
    ENVOY_LIST_EMPTY("envoy.list-empty", "<tag:'CRATES'> <body>No file names an envoy."),
    ENVOY_STATE_RUNNING("envoy.state-running", "running"),
    ENVOY_STATE_WAITING("envoy.state-waiting", "waiting"),
    ENVOY_NEXT_NEVER("envoy.next-never", "started by hand"),
    PICK_NOTHING_TAKEN(
            "pick.nothing-taken", "<tag:'CRATES'> <body>You took nothing, so your key is back where it was."),
    PLACE_NOTHING_THERE("place.nothing-there", "<etag:'ERROR'> <body>No crate stands at that block."),
    TOOL_NO_ROOM(
            "place.tool-no-room", "<etag:'ERROR'> <body>Your inventory is full, so the link tool has nowhere to go."),
    TOOL_GIVEN(
            "place.tool-given",
            "<tag:'CRATES'> <body>The link tool for <value><crate><body> is in your hand."
                    + " Right click a block to place it, left click one to take it off."),
    RESET_COOLDOWN(
            "reset.cooldown",
            "<tag:'CRATES'> <body>The cooldown of <value><crate><body> is cleared for <value><player><body>."),
    RESET_PLAYER_LIMIT(
            "reset.player-limit",
            "<tag:'CRATES'> <body>The win limits of <value><crate><body> are cleared for <value><player><body>."),
    RESET_GLOBAL_LIMIT(
            "reset.global-limit",
            "<tag:'CRATES'> <body>The server wide win limits of <value><crate><body> are cleared."),
    REROLL_GRANTED(
            "reroll.granted", "<tag:'CRATES'> <body><value><player><body> now holds <value><amount><body> rerolls."),
    REROLL_NONE("reroll.none", "<etag:'ERROR'> <body>You have no reroll left."),
    REROLL_USED("reroll.used", "<tag:'CRATES'> <body>You rolled again and won <value><reward><body>."),
    REROLL_ACCEPTED("reroll.accepted", "<tag:'CRATES'> <body>You kept <value><reward><body>."),
    REROLL_WAITING(
            "reroll.waiting", "<tag:'CRATES'> <body>Keep it or roll again. Until you do, it waits in your rewards."),
    REROLL_TAKEN(
            "reroll.taken", "<etag:'ERROR'> <body>That reward is no longer waiting, so it cannot be rolled again."),
    REROLL_NOTHING(
            "reroll.nothing", "<etag:'ERROR'> <body>The crate had nothing else to give, so you keep what you won."),
    MILESTONE_REACHED(
            "milestone.reached",
            "<tag:'CRATES'> <body>You reached <value><openings><body> openings of <value><crate><body>."),
    MILESTONE_REACHED_EVERY_CRATE(
            "milestone.reached-every-crate",
            "<tag:'CRATES'> <body>You reached <value><openings><body> openings of any crate."),
    MILESTONE_CLAIMED(
            "milestone.claimed", "<tag:'CRATES'> <body>You took the milestone at <value><openings><body> openings."),
    MILESTONE_NOT_READY("milestone.not-ready", "<etag:'ERROR'> <body>You have not reached that milestone."),
    LOG_ROW(
            "log.row",
            "<dim><value><when> <body><value><player> <dim>-> <value><reward> <dim>(<subtext><chance><dim>)"),
    LOG_EMPTY("log.empty", "<tag:'CRATES'> <body>The log has nothing that matches."),
    LOG_HEADER("log.header", "<h:'Log'> <dim><value><filter>"),
    MIGRATE_UNKNOWN("migrate.unknown", "<etag:'ERROR'> <body>There is nothing to read from <value><plugin><body>."),
    MIGRATE_DONE(
            "migrate.done",
            "<tag:'CRATES'> <body>Read <value><crates><body> crates and <value><keys><body> keys from <value><plugin><body>."),
    MIGRATE_NOTHING(
            "migrate.nothing",
            "<etag:'ERROR'> <body>No folder of <value><plugin><body> stands beside this plugin, so nothing was read."),
    MIGRATE_REPORT(
            "migrate.report",
            "<tag:'CRATES'> <body><value><count><body> settings did not come across. They are named in <value><file><body>."),
    MIGRATE_FAILED("migrate.failed", "<etag:'ERROR'> <body>The migration failed. The console holds the reason."),
    EDITOR_REWARD_ADDED("editor.reward-added", "<tag:'CRATES'> <body>The reward <value><reward><body> is written."),
    EDITOR_REWARD_REMOVED("editor.reward-removed", "<tag:'CRATES'> <body>The reward <value><reward><body> is gone."),
    EDITOR_REWARD_IS_THE_LAST(
            "editor.reward-is-the-last",
            "<etag:'ERROR'> <body>A crate has to give something. Write another reward before you delete this one."),

    EDITOR_REWARD_NEEDS_AN_ITEM(
            "editor.reward-needs-an-item", "<etag:'ERROR'> <body>Hold the item the reward gives, then click again."),
    EDITOR_CREATED("editor.created", "<tag:'CRATES'> <body>The crate <value><crate><body> is written."),
    EDITOR_EXISTS("editor.exists", "<etag:'ERROR'> <body>A crate called <value><crate><body> already exists."),
    EDITOR_DELETED("editor.deleted", "<tag:'CRATES'> <body>The crate <value><crate><body> is gone."),
    EDITOR_KEY_MADE("editor.key-made", "<tag:'CRATES'> <body>The key <value><key><body> is written."),
    EDITOR_KEY_THERE("editor.key-there", "<etag:'ERROR'> <body>A key called <value><key><body> already exists."),
    EDITOR_KEY_GONE("editor.key-gone", "<tag:'CRATES'> <body>The key <value><key><body> is gone."),
    EDITOR_KEY_MISSING("editor.key-missing", "<etag:'ERROR'> <body>There is no key called <value><key><body>."),
    EDITOR_OFF(
            "editor.off",
            "<etag:'ERROR'> <body>The in-game editor is off on this server."
                    + " Turn it on with <value>editor.enabled<body> in config.conf."),
    EDITOR_BAD_ID(
            "editor.bad-id",
            "<etag:'ERROR'> <body><value><input><body> is not an id. Use lower case letters, digits, a dash or an underscore."),
    MENU_MISSING("menu.missing", "<etag:'ERROR'> <body>The window <value><menu><body> has no file, so it cannot open."),
    MENU_UNAVAILABLE(
            "menu.unavailable", "<etag:'ERROR'> <body>That window cannot be read right now. Try again in a moment."),
    MENU_TITLE_CRATES("menu.title.crates", "Crates"),
    MENU_TITLE_PREVIEW("menu.title.preview", "<crate>"),
    MENU_TITLE_KEYS("menu.title.keys", "Keys"),
    MENU_TITLE_PENDING("menu.title.pending", "Waiting rewards"),
    MENU_TITLE_COST("menu.title.cost", "What it costs"),
    MENU_TITLE_REROLL("menu.title.reroll", "Roll again"),
    MENU_TITLE_BULK("menu.title.bulk", "What you opened"),
    MENU_TITLE_MILESTONES("menu.title.milestones", "Milestones"),
    MENU_TITLE_LOG("menu.title.log", "The log"),
    MENU_TITLE_EDITOR("menu.title.editor", "Crate editor"),
    MENU_TITLE_EDITOR_ROOT("menu.title.editor-root", "Editor"),
    MENU_TITLE_KEY_EDITOR("menu.title.editor-keys", "Key editor"),
    MENU_BUTTON_PREVIOUS("menu.button.previous", "<accent>← Previous page"),
    MENU_BUTTON_NEXT("menu.button.next", "<accent>→ Next page"),
    MENU_BUTTON_BACK("menu.button.back", "<accent>« Back"),
    MENU_LORE_DESCRIPTION("menu.lore.description", "Description"),
    MENU_LORE_DETAILS("menu.lore.details", "Details"),
    MENU_SEPARATOR("menu.separator", "<dim>, "),
    MENU_CRATES_KEYS_TITLE("menu.crates.keys.title", "Your keys"),
    MENU_CRATES_KEYS_CRUMB("menu.crates.keys.crumb", "Crates"),
    MENU_CRATES_KEYS_DESCRIPTION("menu.crates.keys.description", "Every key you hold, and the\ncrates each one opens."),
    MENU_CRATES_KEYS_ACTION("menu.crates.keys.action", "<cta>Click<subtext> to see them."),
    MENU_CRATES_PENDING_TITLE("menu.crates.pending.title", "Waiting rewards"),
    MENU_CRATES_PENDING_CRUMB("menu.crates.pending.crumb", "Crates"),
    MENU_CRATES_PENDING_DESCRIPTION(
            "menu.crates.pending.description", "What this plugin owes you.\nNothing here is ever lost."),
    MENU_CRATES_PENDING_ACTION("menu.crates.pending.action", "<cta>Click<subtext> to take them."),
    MENU_CRATE_CRUMB("menu.crate.crumb", "Crate"),
    MENU_CRATE_DESCRIPTION("menu.crate.description", "Spend a key and see what comes out."),
    MENU_CRATE_DESCRIPTION_PAID("menu.crate.description-paid", "Pay what it costs and see what comes out."),
    MENU_CRATE_KEYS_LABEL("menu.crate.keys-label", "Keys you hold"),
    MENU_CRATE_COOLDOWN_LABEL("menu.crate.cooldown-label", "Next opening"),
    MENU_CRATE_READY("menu.crate.ready", "<good>Ready now"),
    MENU_CRATE_ACTION_OPEN("menu.crate.action-open", "<cta>Right click<subtext> to open."),
    MENU_CRATE_ACTION_PREVIEW("menu.crate.action-preview", "<cta>Left click<subtext> to look inside."),
    MENU_CRATE_ACTION_LOCKED("menu.crate.action-locked", "<muted>You cannot open this one."),
    MENU_REWARD_CRUMB("menu.reward.crumb", "Reward"),
    MENU_REWARD_WEIGHT_LABEL("menu.reward.weight-label", "Weight"),
    MENU_REWARD_CHANCE_LABEL("menu.reward.chance-label", "Your chance"),
    MENU_REWARD_CHANCE_VALUE("menu.reward.chance-value", "<value><chance>%"),
    MENU_REWARD_CHANCE_GUARANTEED("menu.reward.chance-guaranteed", "<value><caps>Only on its guarantee</caps>"),
    MENU_REWARD_RARITY_LABEL("menu.reward.rarity-label", "Rarity"),
    MENU_REWARD_GROUP_LABEL("menu.reward.group-label", "Group"),
    MENU_REWARD_STATE_LABEL("menu.reward.state-label", "State"),
    MENU_REWARD_UNWINNABLE("menu.reward.unwinnable", "<warn>Locked"),
    MENU_REWARD_EXHAUSTED("menu.reward.exhausted", "<bad>Used up"),
    MENU_REWARD_ODDS_HIDDEN("menu.reward.odds-hidden", "<muted>The odds are not shown on this server."),
    MENU_KEY_CRUMB("menu.key.crumb", "Key"),
    MENU_KEY_HELD_LABEL("menu.key.held-label", "You hold"),
    MENU_KEY_OPENS_LABEL("menu.key.opens-label", "Opens"),
    MENU_PENDING_CRUMB("menu.pending.crumb", "Waiting"),
    MENU_PENDING_FROM_LABEL("menu.pending.from-label", "From"),
    MENU_PENDING_FROM_NO_CRATE("menu.pending.from-no-crate", "<muted>Not from a crate"),
    MENU_PENDING_WHEN_LABEL("menu.pending.when-label", "Won"),
    MENU_PENDING_ACTION_CLAIM("menu.pending.action-claim", "<cta>Click<subtext> to take it."),
    MENU_COST_DESCRIPTION("menu.cost.description", "What this opening takes from you before the reel turns."),
    MENU_MILESTONE_DESCRIPTION(
            "menu.milestone.description", "A reward for opening enough of them. Your count, not the server's."),
    MENU_LOG_DESCRIPTION("menu.log.description", "Something this crate has already given out."),
    MENU_REWARD_DESCRIPTION("menu.reward.description", "One of the things this crate can give, and how likely it is."),
    MENU_REVEAL_DESCRIPTION("menu.reveal.description", "One of the things this crate can give."),
    MENU_PICK_ACTION("menu.pick.action", "<cta>Click<subtext> to take it."),
    MENU_REROLL_WON_DESCRIPTION(
            "menu.reroll.won-description", "What the reel stopped on. Keep it, or spend a roll and try again."),
    MENU_REROLL_AGAIN_DESCRIPTION(
            "menu.reroll.again-description", "Put this one back and draw once more. The roll is spent either way."),
    MENU_KEY_DESCRIPTION("menu.key.description", "What a crate asks for before it opens."),
    MENU_PENDING_DESCRIPTION("menu.pending.description", "Won already, and held here until you have room for it."),
    MENU_BULK_DESCRIPTION("menu.bulk.description", "Everything the keys you spent produced, counted together."),
    MENU_EDITOR_DESCRIPTION("menu.editor.description", "One line of the crate file, as the server reads it."),
    MENU_COST_CRUMB("menu.cost.crumb", "Cost"),
    MENU_COST_AVAILABLE("menu.cost.available", "<good>You can pay this."),
    MENU_COST_UNAVAILABLE("menu.cost.unavailable", "<bad>You cannot pay this."),
    MENU_REROLL_CRUMB("menu.reroll.crumb", "This opening"),
    MENU_REROLL_LOOK("menu.reroll.look", "Look at what you won"),
    MENU_REROLL_ACCEPT("menu.reroll.accept", "<good>Keep it"),
    MENU_REROLL_AGAIN("menu.reroll.again", "Roll again"),
    MENU_REROLL_LEFT_LABEL("menu.reroll.left-label", "Rolls left"),
    MENU_REROLL_WON_LABEL("menu.reroll.won-label", "You won"),
    MENU_REROLL_ACTION_LOOK(
            "menu.reroll.action-look", "<cta>Click<subtext> to read every reward this opening decided."),
    MENU_REROLL_ACTION_ACCEPT("menu.reroll.action-accept", "<cta>Click<subtext> to keep it. The window closes."),
    MENU_REROLL_ACTION_AGAIN("menu.reroll.action-again", "<cta>Click<subtext> to spend one roll."),
    MENU_BULK_CRUMB("menu.bulk.crumb", "Summary"),
    MENU_BULK_OPENED_LABEL("menu.bulk.opened-label", "Opened"),
    MENU_BULK_COUNT_LABEL("menu.bulk.count-label", "How many"),
    MENU_BULK_CAPPED("menu.bulk.capped", "<muted>The operator caps a single call at <value><cap><muted>."),
    MENU_MILESTONE_CRUMB("menu.milestone.crumb", "Milestone"),
    MENU_MILESTONE_PROGRESS_LABEL("menu.milestone.progress-label", "Openings"),
    MENU_MILESTONE_ACTION_CLAIM("menu.milestone.action-claim", "<cta>Click<subtext> to take it."),
    MENU_MILESTONE_ACTION_WAITING("menu.milestone.action-waiting", "<muted>Keep opening."),
    MENU_MILESTONE_ACTION_CLAIMED("menu.milestone.action-claimed", "<good>You took this one."),
    MENU_MILESTONE_SCOPE_LABEL("menu.milestone.scope-label", "Counts"),
    MENU_MILESTONE_SCOPE_CRATE("menu.milestone.scope-crate", "<value><crate>"),
    MENU_MILESTONE_SCOPE_EVERY_CRATE("menu.milestone.scope-every-crate", "<value>Every crate"),
    MENU_EDITOR_HOME_CRATES("menu.editor.home.crates", "The crates"),
    MENU_EDITOR_HOME_CRATES_DESCRIPTION(
            "menu.editor.home.crates-description", "Everything a crate is: what it costs, what it gives, where it is."),
    MENU_EDITOR_HOME_CRATES_LABEL("menu.editor.home.crates-label", "Crates"),
    MENU_EDITOR_HOME_KEYS("menu.editor.home.keys", "The keys"),
    MENU_EDITOR_HOME_KEYS_DESCRIPTION(
            "menu.editor.home.keys-description", "The item a crate asks for, and how a player gets one."),
    MENU_EDITOR_HOME_KEYS_LABEL("menu.editor.home.keys-label", "Keys"),
    MENU_EDITOR_HOME_ACTION("menu.editor.home.action", "<cta>Click<subtext> to open the list."),
    MENU_KEYEDITOR_CRUMB("menu.key-editor.crumb", "Key setting"),
    MENU_KEYEDITOR_DESCRIPTION("menu.key-editor.description", "One line of the key file, as the server reads it."),
    MENU_KEYEDITOR_NEW("menu.key-editor.new", "<cta>Type an id for the new key."),
    MENU_KEYEDITOR_CREATE_TITLE("menu.key-editor.create.title", "New Key"),
    MENU_KEYEDITOR_CREATE_CRUMB("menu.key-editor.create.crumb", "Key setting"),
    MENU_KEYEDITOR_CREATE_DESCRIPTION(
            "menu.key-editor.create.description", "Make a key under an id you type.\nThe id is its file name."),
    MENU_KEYEDITOR_CREATE_ACTION("menu.key-editor.create.action", "<cta>Click<subtext> to type its id"),
    MENU_KEYEDITOR_NAME("menu.key-editor.name", "Name"),
    MENU_KEYEDITOR_MATERIAL("menu.key-editor.material", "Material"),
    MENU_KEYEDITOR_AMOUNT("menu.key-editor.amount", "How many one key is"),
    MENU_KEYEDITOR_GLOW("menu.key-editor.glow", "Glint"),
    MENU_KEYEDITOR_LORE("menu.key-editor.lore", "The lines under the name"),
    MENU_KEYEDITOR_TRADEABLE("menu.key-editor.tradeable", "Players may send it"),
    MENU_KEYEDITOR_CRAFTING("menu.key-editor.crafting", "Craftable"),
    MENU_KEYEDITOR_SHAPELESS("menu.key-editor.shapeless", "Shapeless"),
    MENU_KEYEDITOR_CRAFT_AMOUNT("menu.key-editor.craft-amount", "How many one craft makes"),
    MENU_KEYEDITOR_CRAFT_NODE("menu.key-editor.craft-node", "Permission to craft"),
    MENU_KEYEDITOR_RECIPE("menu.key-editor.recipe", "The nine bench squares"),
    MENU_KEYEDITOR_ORDER("menu.key-editor.order", "Where it sits in the key window"),
    MENU_KEYEDITOR_HIDDEN("menu.key-editor.hidden", "Kept off the key window"),
    MENU_KEYEDITOR_STORE("menu.key-editor.store", "What a player with none is told"),
    MENU_KEYEDITOR_LEFT("menu.key-editor.left", "What a left click runs"),
    MENU_KEYEDITOR_RIGHT("menu.key-editor.right", "What a right click runs"),
    MENU_EDITOR_CRUMB("menu.editor.crumb", "Editor"),
    MENU_EDITOR_ID_LABEL("menu.editor.id-label", "Id"),
    MENU_EDITOR_REWARDS_LABEL("menu.editor.rewards-label", "Rewards"),
    MENU_EDITOR_ACTION_EDIT("menu.editor.action-edit", "<cta>Left click<subtext> to change what it is."),
    MENU_EDITOR_ACTION_REWARDS("menu.editor.action-rewards", "<cta>Right click<subtext> to build its rewards."),
    MENU_EDITOR_NEW("menu.editor.new", "<cta>Type an id for the new crate."),
    MENU_EDITOR_CREATE_TITLE("menu.editor.create.title", "New Crate"),
    MENU_EDITOR_CREATE_CRUMB("menu.editor.create.crumb", "Editor"),
    MENU_EDITOR_CREATE_DESCRIPTION(
            "menu.editor.create.description", "Make a crate under an id you type.\nThe id is its file name."),
    MENU_EDITOR_CREATE_ACTION("menu.editor.create.action", "<cta>Click<subtext> to type its id"),
    MENU_EDITOR_DELETE("menu.editor.delete", "<bad>Delete this crate"),
    MENU_EDITOR_DELETE_CONFIRM("menu.editor.delete-confirm", "Delete it?"),
    MENU_EDITOR_NAME("menu.editor.name", "Name"),
    MENU_EDITOR_KEY("menu.editor.key", "Key"),
    MENU_EDITOR_KEY_AMOUNT("menu.editor.key-amount", "Keys per opening"),
    MENU_EDITOR_ANIMATION("menu.editor.animation", "Animation"),
    MENU_EDITOR_COOLDOWN("menu.editor.cooldown", "Cooldown in seconds"),
    MENU_EDITOR_PERMISSION("menu.editor.permission", "Permission"),
    MENU_EDITOR_IDLE("menu.editor.idle", "Idle effect"),
    MENU_EDITOR_NO_REPEAT("menu.editor.no-repeat", "One reward at most once"),
    MENU_EDITOR_BULK_CAP("menu.editor.bulk-cap", "How many one bulk opening makes"),
    MENU_EDITOR_BULK_ANNOUNCE("menu.editor.bulk-announce", "What a bulk run tells the server"),
    MENU_EDITOR_BULK_EACH("menu.editor.bulk-each", "Every win"),
    MENU_EDITOR_BULK_ONCE("menu.editor.bulk-once", "The best one, once"),
    MENU_EDITOR_BULK_NEVER("menu.editor.bulk-never", "Nothing"),
    MENU_EDITOR_SELECTION("menu.editor.selection", "The player picks, nothing is rolled"),
    MENU_EDITOR_SELECTION_PICKS("menu.editor.selection-picks", "How many the player takes"),
    MENU_EDITOR_SELECTION_FACES("menu.editor.selection-faces", "How many are shown to pick from"),
    MENU_EDITOR_SELECTION_FACE_DOWN("menu.editor.selection-face-down", "The faces are hidden until taken"),
    MENU_EDITOR_KEY_KIND("menu.editor.key-kind", "What kind of key it takes"),

    MENU_EDITOR_KEY_KIND_PHYSICAL("menu.editor.key-kind-physical", "An item in the hand"),

    MENU_EDITOR_KEY_KIND_VIRTUAL("menu.editor.key-kind-virtual", "A balance in their name"),

    MENU_EDITOR_KEY_KIND_EITHER("menu.editor.key-kind-either", "Either of the two"),

    MENU_EDITOR_SHAPE("menu.editor.shape", "Where the crate is"),

    MENU_EDITOR_SHAPE_BLOCK("menu.editor.shape-block", "A block in the world"),

    MENU_EDITOR_SHAPE_MENU("menu.editor.shape-menu", "A window, with nothing placed"),

    MENU_EDITOR_SHAPE_MATERIAL("menu.editor.shape-material", "What the block is"),

    MENU_EDITOR_VISIBILITY("menu.editor.visibility", "Who sees the opening"),

    MENU_EDITOR_VISIBILITY_OPENER("menu.editor.visibility-opener", "Only the player opening it"),

    MENU_EDITOR_VISIBILITY_RADIUS("menu.editor.visibility-radius", "Everyone within the radius"),

    MENU_EDITOR_VISIBILITY_EVERYONE("menu.editor.visibility-everyone", "Everyone on the server"),

    MENU_EDITOR_VISIBILITY_DISTANCE("menu.editor.visibility-distance", "How far the radius reaches"),

    MENU_EDITOR_BROADCAST("menu.editor.broadcast", "A win is announced"),

    MENU_EDITOR_BROADCAST_THRESHOLD("menu.editor.broadcast-threshold", "From which rarity order upward"),

    MENU_EDITOR_WORLDS("menu.editor.worlds", "Which worlds it works in"),

    MENU_EDITOR_WORLDS_BLACKLIST("menu.editor.worlds-blacklist", "Everywhere except the list"),

    MENU_EDITOR_WORLDS_WHITELIST("menu.editor.worlds-whitelist", "Only the worlds in the list"),

    MENU_EDITOR_WORLDS_LIST("menu.editor.worlds-list", "The worlds the rule names"),

    MENU_EDITOR_COST("menu.editor.cost", "What an opening costs besides keys"),

    MENU_EDITOR_REQUIREMENTS("menu.editor.requirements", "What a player must satisfy to open"),

    MENU_EDITOR_EFFECTS_OPEN("menu.editor.effects-open", "What an opening does"),

    MENU_EDITOR_EFFECTS_WIN("menu.editor.effects-win", "What a win does"),

    MENU_EDITOR_PICK("menu.editor.pick", "Pick one"),

    MENU_EDITOR_REWARD_ICON("menu.editor.reward.icon", "The face shown in the preview"),

    MENU_EDITOR_REWARD_ICON_HINT("menu.editor.reward.icon-hint", "The item it gives"),

    MENU_EDITOR_REWARD_GUARANTEE("menu.editor.reward.guarantee", "When it is guaranteed"),

    MENU_EDITOR_REWARD_GUARANTEE_NONE("menu.editor.reward.guarantee-none", "Never, it only rolls"),

    MENU_EDITOR_REWARD_GUARANTEE_ONCE("menu.editor.reward.guarantee-once", "Once, at that opening"),

    MENU_EDITOR_REWARD_GUARANTEE_EVERY("menu.editor.reward.guarantee-every", "At every one of them"),

    MENU_EDITOR_REWARD_GUARANTEE_AT("menu.editor.reward.guarantee-at", "Which opening it lands on"),

    MENU_EDITOR_REWARD_LINKED("menu.editor.reward.linked", "Rewards it hands over as well"),

    MENU_EDITOR_REWARD_LUCK("menu.editor.reward.luck", "A rank can make it likelier"),

    MENU_EDITOR_REWARD_FALLBACK("menu.editor.reward.fallback", "Given when nothing else can be"),

    MENU_EDITOR_REWARD_RARITY_NONE("menu.editor.reward.rarity-none", "No rarity"),

    MENU_EDITOR_ON("menu.editor.on", "<good>On"),
    MENU_EDITOR_OFF("menu.editor.off", "<muted>Off"),

    MENU_EDITOR_VALUE("menu.editor.value", "<value>"),
    MENU_EDITOR_VALUE_WORDS("menu.editor.value-words", "<value><caps><words></caps>"),

    MENU_EDITOR_ACTION("menu.editor.action", "<cta>Click</cta> to write a new value"),

    MENU_EDITOR_ACTION_TOGGLE("menu.editor.action-toggle", "<cta>Click</cta> to turn it on and off"),

    MENU_EDITOR_ACTION_LIST("menu.editor.action-list", "<cta>Click</cta> to write the lines one at a time"),

    MENU_EDITOR_ACTION_ITEM("menu.editor.action-item", "<cta>Hold the item and click</cta> to hand it over"),

    MENU_EDITOR_CRATE_CRUMB("menu.editor.crate-crumb", "Crate setting"),

    MENU_EDITOR_REWARD_CRUMB("menu.editor.reward.crumb", "Reward setting"),

    MENU_EDITOR_REWARD_TILE_CRUMB("menu.editor.reward.tile-crumb", "Reward"),

    MENU_EDITOR_REWARD_TILE_DESCRIPTION(
            "menu.editor.reward.tile-description",
            "One thing this crate can give, and everything that decides when it does."),

    MENU_EDITOR_REWARD_TILE_ACTION("menu.editor.reward.tile-action", "<cta>Click</cta> to edit this reward"),

    MENU_EDITOR_REWARD_DESCRIPTION(
            "menu.editor.reward.description", "One line of this reward, as the server reads it."),

    MENU_EDITOR_REWARD_CHANCE_LABEL("menu.editor.reward.chance-label", "Chance"),

    MENU_EDITOR_REWARD_GIVES_LABEL("menu.editor.reward.gives-label", "Gives"),
    MENU_EDITOR_REWARD_FACT("menu.editor.reward.fact", "<value><caps><fact></caps>"),
    MENU_EDITOR_REWARD_GIVES_ITEM("menu.editor.reward.gives-item", "<value><caps><amount> <item></caps>"),
    MENU_EDITOR_REWARD_GUARANTEED_EVERY(
            "menu.editor.reward.guaranteed-every", "<value><caps>Every <opening> openings</caps>"),
    MENU_EDITOR_REWARD_GUARANTEED_ONCE(
            "menu.editor.reward.guaranteed-once", "<value><caps>At opening <opening></caps>"),

    MENU_EDITOR_REWARD_ANYONE("menu.editor.reward.anyone", "<value><caps>Anyone</caps>"),

    MENU_EDITOR_REWARD_EMPTY("menu.editor.reward.empty", "This crate gives nothing yet."),

    MENU_EDITOR_REWARD_CREATE("menu.editor.reward.create", "<cta>Make a reward of what you are holding"),

    MENU_EDITOR_REWARD_DELETE("menu.editor.reward.delete", "<bad>Delete this reward"),

    MENU_EDITOR_REWARD_DELETE_CONFIRM("menu.editor.reward.delete-confirm", "Delete this reward?"),

    MENU_EDITOR_REWARD_ITEM("menu.editor.reward.item", "The item it gives"),

    MENU_EDITOR_REWARD_ITEM_HINT("menu.editor.reward.item-hint", "Hold one and click"),

    MENU_EDITOR_REWARD_NAME("menu.editor.reward.name", "Name in the preview"),

    MENU_EDITOR_REWARD_LORE("menu.editor.reward.lore", "Lore in the preview"),

    MENU_EDITOR_LIST_TITLE("menu.editor.list.title", "Lines"),

    MENU_EDITOR_LIST_ENTRY("menu.editor.list.entry", "<value><entry>"),

    MENU_EDITOR_LIST_HINTS(
            "menu.editor.list.hints",
            "<cta>Shift left click</cta> to write it again"
                    + "<newline><cta>Shift right click</cta> to take it out"
                    + "<newline><cta>Left click</cta> to move it up"
                    + "<newline><cta>Right click</cta> to move it down"),

    MENU_EDITOR_LIST_ADD("menu.editor.list.add", "<cta>Write another line"),

    MENU_EDITOR_LIST_ADD_PROMPT("menu.editor.list.add-prompt", "<cta>Type the new line."),

    MENU_EDITOR_LIST_EDIT_PROMPT("menu.editor.list.edit-prompt", "<cta>Type this line again."),

    MENU_EDITOR_LIST_REMOVE_CONFIRM("menu.editor.list.remove-confirm", "Take this line out?"),

    MENU_EDITOR_LIST_EMPTY("menu.editor.list.empty", "<muted>Nothing"),

    MENU_EDITOR_REWARD_WEIGHT("menu.editor.reward.weight", "How likely"),

    MENU_EDITOR_REWARD_RARITY("menu.editor.reward.rarity", "Rarity"),

    MENU_EDITOR_REWARD_PERMISSION("menu.editor.reward.permission", "Who may win it"),

    MENU_EDITOR_REWARD_ANNOUNCE("menu.editor.reward.announce", "Announced to the server"),

    MENU_EDITOR_REWARD_COMMANDS("menu.editor.reward.commands", "Commands it runs"),

    MENU_EDITOR_REWARD_MONEY("menu.editor.reward.money", "Money it pays"),

    MENU_EDITOR_REWARD_PLAYER_LIMIT("menu.editor.reward.player-limit", "Times one player may win it"),

    MENU_EDITOR_REWARD_GLOBAL_LIMIT("menu.editor.reward.global-limit", "Times the server may win it"),
    MENU_LOG_CRUMB("menu.log.crumb", "A win"),
    MENU_LOG_CRATE_LABEL("menu.log.crate-label", "Crate"),
    MENU_LOG_REWARD_LABEL("menu.log.reward-label", "Reward"),
    MENU_LOG_CHANCE_LABEL("menu.log.chance-label", "Chance at the time"),
    MENU_LOG_WHEN_LABEL("menu.log.when-label", "When"),
    TIME_DAYS("time.days", "<value><days><body>d <value><hours><body>h"),
    TIME_HOURS("time.hours", "<value><hours><body>h <value><minutes><body>m"),
    TIME_MINUTES("time.minutes", "<value><minutes><body>m <value><seconds><body>s"),
    TIME_SECONDS("time.seconds", "<value><seconds><body>s");

    public static final String DOCTOR_CHECKS = "admin.doctor.check";

    private final String path;
    private final String defaultTemplate;

    Keys(String path, String defaultTemplate) {
        this.path = path;
        this.defaultTemplate = defaultTemplate;
    }

    @Override
    public String path() {
        return path;
    }

    @Override
    public String defaultTemplate() {
        return defaultTemplate;
    }
}
