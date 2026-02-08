package com.asgard.core.serialization.yaml

import com.asgard.core.serialization.yaml.impl.YamlMapperDefault
import com.asgard.core.serialization.yaml.yamlMapper

actual fun yamlMapper(): YamlMapper = YamlMapperDefault()
