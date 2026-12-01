# Research Trees

A tree is one JSON file in `data/<ns>/conflux/research/`. Besides `title`, `description` (markdown) and `nodes`, a tree can set:

- **discipline** - marks it as that discipline's main tree. Researching in it commits the team to the discipline.
- **requires_discipline** - the tree is only visible to, and only researchable by, teams that chose this discipline.
- **group** - the heading the terminal's sidebar files it under.
- **switch_cost** - what leaving the discipline costs once committed.

## No trees ship by default

Conflux no longer includes any research tree. Packs write their own, as datapack files or in `config/phoenix_conflux/research/`. Until a player has chosen a discipline, the terminal lists every tree of every discipline so they can read what each path holds; a node can only be researched in a tree the team is allowed into.

## How the sidebar is laid out

Trees are filed under their `group`, in this order: Basics, Foundations, Discipline, Tiers, Dispensations, Chronicle, Space. Any other group sorts after these. A group can be nested with `/`.

## Writing lore

Node `lore` and tree `description` are markdown, rendered with the Phoenix Wiki renderer: headings, bold, lists, callouts, tables and item icons all work.
