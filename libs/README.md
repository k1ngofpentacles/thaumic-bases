Put the jars this mod compiles against here. They are compile-only and gitignored; never commit them.

Required (both are in the moving castle pack's `mods` folder: copy them across):
- `thaumaturge-1.21.1-NeoForge-1.1.1.jar` (All Rights Reserved)
- `curios-neoforge-9.6.1-1.21.1.jar` (B2's casting bracelets are Curios items)

B4 needs no Create jar: the brass recipes use Create's item ids (`create:brass_nugget`) and block texture (`create:block/brass_block`) as data.

B6 compiles its Dynamic Trees glue (`compat/dynamictrees/`) against `dynamictrees-neoforge-1.21.1-1.7.2.jar` (also in the pack's `mods` folder). It is optional at run time: nothing outside that package loads a Dynamic Trees class unless the mod is installed.
