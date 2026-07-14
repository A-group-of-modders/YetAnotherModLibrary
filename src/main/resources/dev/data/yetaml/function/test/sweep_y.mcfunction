scoreboard players set $row df_grid 0
function yetaml:test/sweep_z
scoreboard players add $layer df_grid 1
execute if score $layer df_grid matches ..19 run execute positioned ~ ~2 ~ run function yetaml:test/sweep_y