package io.cribest7890.easyclient.ocs;

import io.cribest7890.easyclient.api.EasyModule;
import io.cribest7890.easyclient.module.ModuleDescriptor;

public final class OcsModule extends EasyModule {
    private final OcsEngine.OcsProgram program;

    public OcsModule(ModuleDescriptor descriptor, OcsEngine.OcsProgram program) {
        this.program = program;
        applyMetadata(
                descriptor.id(),
                descriptor.name(),
                descriptor.description(),
                descriptor.author(),
                descriptor.version(),
                descriptor.category()
        );
        setExternal(true);
    }

    public OcsEngine.OcsProgram program() {
        return program;
    }
}
