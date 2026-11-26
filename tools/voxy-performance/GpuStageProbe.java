package dev.comfyfluffy.caustica.rt;

import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.*;
import static org.lwjgl.vulkan.VK10.*;

/** Diagnostic JAR only. Read results when the existing graphics-use fence releases push-ring slot 0. */
final class GpuStageProbe {
    private static final int QUERIES = 8;
    private static VkDevice device;
    private static long pool, counterMask, sampleNanos;
    private static float period;
    private static int slotVisits;
    private static boolean pending, recording;

    static void begin(RtContext ctx, VkCommandBuffer cmd, int slot) {
        recording = false;
        if (slot != 0) return;
        try (var stack = MemoryStack.stackPush()) {
            if (pool == 0) {
                device = ctx.vk();
                var physical = device.getPhysicalDevice();
                var count = stack.ints(0);
                vkGetPhysicalDeviceQueueFamilyProperties(physical, count, null);
                var families = VkQueueFamilyProperties.malloc(count.get(0), stack);
                vkGetPhysicalDeviceQueueFamilyProperties(physical, count, families);
                int bits = families.get(ctx.device().graphicsQueue().queueFamilyIndex()).timestampValidBits();
                if (bits == 0) throw new IllegalStateException("Graphics queue has no timestamps");
                counterMask = -1L >>> (64 - bits);
                var properties = VkPhysicalDeviceProperties.malloc(stack);
                vkGetPhysicalDeviceProperties(physical, properties);
                period = properties.limits().timestampPeriod();
                var info = VkQueryPoolCreateInfo.calloc(stack).sType$Default()
                        .queryType(VK_QUERY_TYPE_TIMESTAMP).queryCount(QUERIES);
                var handle = stack.mallocLong(1);
                int status = vkCreateQueryPool(device, info, null, handle);
                if (status != VK_SUCCESS) throw new IllegalStateException("vkCreateQueryPool " + status);
                pool = handle.get(0);
            }
            if (pending) {
                var ticks = stack.mallocLong(QUERIES);
                int status = vkGetQueryPoolResults(device, pool, 0, QUERIES, ticks, Long.BYTES, VK_QUERY_RESULT_64_BIT);
                if (status == VK_NOT_READY) return;
                if (status != VK_SUCCESS) throw new IllegalStateException("vkGetQueryPoolResults " + status);
                var line = new StringBuilder("GPUSTAGE ").append(sampleNanos);
                for (int i = 1; i < QUERIES; i++) {
                    long delta = (ticks.get(i) - ticks.get(i-1)) & counterMask;
                    line.append(' ').append(delta * (double)period / 1_000_000);
                }
                System.out.println(line);
                pending = false;
            }
            if ((slotVisits++ % 8) != 0) return;
            vkCmdResetQueryPool(cmd, pool, 0, QUERIES);
            vkCmdWriteTimestamp(cmd, VK_PIPELINE_STAGE_TOP_OF_PIPE_BIT, pool, 0);
            sampleNanos = System.nanoTime();
            recording = true;
        }
    }

    static void mark(VkCommandBuffer cmd, int index) {
        if (recording) vkCmdWriteTimestamp(cmd, VK_PIPELINE_STAGE_BOTTOM_OF_PIPE_BIT, pool, index);
    }

    static void submitted() {
        if (recording) pending = true;
        recording = false;
    }

    static void destroy() {
        if (pool != 0) vkDestroyQueryPool(device, pool, null);
        pool = 0;
        pending = recording = false;
    }
}
