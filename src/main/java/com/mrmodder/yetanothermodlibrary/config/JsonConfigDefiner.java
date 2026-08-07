package com.mrmodder.yetanothermodlibrary.config;

import com.mrmodder.yetanothermodlibrary.api.abstractClasses.abstractJsonConfigDefiner;
import com.mrmodder.yetanothermodlibrary.api.json.JsonVariables;

public class JsonConfigDefiner extends abstractJsonConfigDefiner {

    public static void defineAll()
    {
        JsonVariables.define("com.mrmodder.yetanothermodlibrary.config.JsonConfigStorage#testGradientLower", "testGradientLower");
        JsonVariables.define("com.mrmodder.yetanothermodlibrary.config.JsonConfigStorage#testGradientUpper", "testGradientUpper");
    }
}
