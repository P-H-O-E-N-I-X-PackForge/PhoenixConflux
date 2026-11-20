# Research Trees

A tree is one JSON file in `data/<ns>/conflux/research/`. Besides `title`, `description` (markdown) and `nodes`, a tree can set:

- **discipline** - marks it as that discipline's main tree. Researching in it commits the team to the discipline.
- **requires_discipline** - the tree is only visible to, and only researchable by, teams that chose this discipline.
- **group** - the heading the terminal's sidebar files it under.
- **switch_cost** - what leaving the discipline costs once committed.

## How the sidebar is laid out

Trees are filed under a `group`, in this order:

- **Basics** - one small starter tree per discipline (*Kindling*, *First Growth*, *First Light*). It is the first thing a player sees after choosing, and only differs a little between disciplines: a starter kit and a few flags.
- **Foundations** - Material Science, shared by everyone.
- **Discipline** - the discipline's main tree: about ten large nodes, the discipline's own identity rather than general gating. Researching here commits the team.
- **Tiers** - the voltage ladder, shared by everyone: *Dawn of Current* (LV-HV), *Age of Circuitry* (EV-LuV) and *Beyond the Sun* (ZPM-UHV), one node per tier, each setting a `tier_<name>` flag (`tier_lv`, `tier_mv`, ... `tier_uhv`).
- **Dispensations** - the concessions that lift a discipline's recipe restrictions, for a price.
- **Chronicle** - the deep named tree of each discipline: *The Ashen Codex* (Phoenix), *The Listening Library* (Sculk), *The Unlit Atlas* (Void), *The First Lock* and *The Second Seal* (the sealed disciplines).
- **Space** - Deep Space: rocketry, survey signals, and one node for each kind of mission (`space_extraction`, `space_outposts`, `space_stations`, `space_rescue`, `space_shells`). Continuum asks these through gate bindings, per kind and per body or system; see the progression cookbook.

## Writing lore

Node `lore` and tree `description` are markdown, rendered with the Phoenix Wiki renderer: headings, bold, lists, callouts, tables and item icons all work.
