package perf;

import java.lang.classfile.*;
import java.lang.classfile.instruction.ReturnInstruction;
import java.lang.constant.*;
import java.lang.instrument.*;
import java.security.ProtectionDomain;

/** Timestamp the release LWJGL entry point shared by Minecraft and Caustica. */
public class PresentAgent {
    public static void premain(String args, Instrumentation instrumentation) {
        Recorder.start();
        instrumentation.addTransformer(new ClassFileTransformer() {
            @Override public byte[] transform(ClassLoader loader, String name, Class<?> old,
                                              ProtectionDomain domain, byte[] original) {
                if (!"org/lwjgl/vulkan/KHRSwapchain".equals(name)) return null;
                var cf = ClassFile.of();
                return cf.transformClass(cf.parse(original), ClassTransform.transformingMethodBodies(
                        m -> m.methodName().equalsString("vkQueuePresentKHR") &&
                                m.methodType().equalsString("(Lorg/lwjgl/vulkan/VkQueue;Lorg/lwjgl/vulkan/VkPresentInfoKHR;)I"),
                        (builder, element) -> {
                            if (element instanceof ReturnInstruction) {
                                builder.dup().invokestatic(ClassDesc.of("perf.Recorder"), "present",
                                        MethodTypeDesc.ofDescriptor("(I)V"));
                            }
                            builder.with(element);
                        }));
            }
        });
    }
}
