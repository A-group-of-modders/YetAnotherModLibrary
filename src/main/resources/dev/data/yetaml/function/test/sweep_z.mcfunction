scoreboard players set $col df_grid 0
function yetaml:test/sweep_x
scoreboard players add $row df_grid 1
execute if score $row df_grid matches ..39 run execute positioned ~ ~ ~2 run function yetaml:test/sweep_z