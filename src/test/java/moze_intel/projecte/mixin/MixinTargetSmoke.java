package moze_intel.projecte.mixin;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Checks vanilla Mixin targets without loading game classes or starting Fabric/Minecraft. */
public final class MixinTargetSmoke {
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String REDIRECT = "Lorg/spongepowered/asm/mixin/injection/Redirect;";
    private static final String MODIFY_RETURN = "Lcom/llamalad7/mixinextras/injector/ModifyReturnValue;";
    private static final List<String> ERRORS = new ArrayList<>();
    private static int handlers;
    private static int targets;
    private static int skipped;

    public static void main(String[] args) throws IOException {
        try (var stream = MixinTargetSmoke.class.getClassLoader().getResourceAsStream("projecte.mixins.json")) {
            if (stream == null) throw new AssertionError("Missing projecte.mixins.json");
            var config = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            String prefix = config.get("package").getAsString().replace('.', '/') + "/";
            for (String section : List.of("mixins", "client")) {
                for (var entry : config.getAsJsonArray(section)) {
                    checkMixin(readClass(prefix + entry.getAsString().replace('.', '/')));
                }
            }
        }
        if (!ERRORS.isEmpty()) throw new AssertionError(String.join("\n", ERRORS));
        System.out.printf("PASS: %d vanilla mixin targets, %d injection handlers; %d optional external mixin skipped; no game classes loaded%n",
                targets, handlers, skipped);
    }

    private static ClassNode readClass(String name) throws IOException {
        try (var stream = MixinTargetSmoke.class.getClassLoader().getResourceAsStream(name + ".class")) {
            if (stream == null) throw new AssertionError("Missing class bytes: " + name);
            var node = new ClassNode();
            new ClassReader(stream).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return node;
        }
    }

    private static Object value(AnnotationNode annotation, String key, Object fallback) {
        if (annotation.values != null) {
            for (int i = 0; i < annotation.values.size(); i += 2) {
                if (key.equals(annotation.values.get(i))) return annotation.values.get(i + 1);
            }
        }
        return fallback;
    }

    private static List<AnnotationNode> annotations(List<AnnotationNode> visible, List<AnnotationNode> invisible) {
        var result = new ArrayList<AnnotationNode>();
        if (visible != null) result.addAll(visible);
        if (invisible != null) result.addAll(invisible);
        return result;
    }

    private static boolean isStatic(int access) {
        return (access & Opcodes.ACC_STATIC) != 0;
    }

    private static void require(boolean condition, String message) {
        if (!condition) ERRORS.add(message);
    }

    private static void checkMixin(ClassNode mixin) throws IOException {
        var annotation = annotations(mixin.visibleAnnotations, mixin.invisibleAnnotations).stream()
                .filter(a -> a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")).findFirst().orElseThrow();
        @SuppressWarnings("unchecked")
        var vanillaTargets = (List<Type>) value(annotation, "value", List.of());
        if (vanillaTargets.isEmpty()) {
            // Only the optional Avaritia compatibility mixin uses an external string target.
            require(mixin.name.endsWith("/compat/AvaritiaCompatsMixin"), "Unexpected external target: " + mixin.name);
            skipped++;
            return;
        }
        for (Type type : vanillaTargets) {
            var target = readClass(type.getInternalName());
            targets++;
            for (var field : mixin.fields) {
                for (var a : annotations(field.visibleAnnotations, field.invisibleAnnotations)) {
                    if (a.desc.equals("Lorg/spongepowered/asm/mixin/Shadow;")) {
                        require(target.fields.stream().anyMatch(f -> f.name.equals(field.name) && f.desc.equals(field.desc)
                                        && isStatic(f.access) == isStatic(field.access)),
                                mixin.name + ": missing shadow field " + field.name + field.desc);
                    }
                }
            }
            for (var handler : mixin.methods) {
                for (var injection : annotations(handler.visibleAnnotations, handler.invisibleAnnotations)) {
                    if (!List.of(INJECT, REDIRECT, MODIFY_RETURN).contains(injection.desc)) continue;
                    handlers++;
                    @SuppressWarnings("unchecked")
                    var selectors = (List<String>) value(injection, "method", List.of());
                    require(!selectors.isEmpty(), "Missing method selector: " + handler.name);
                    for (String selector : selectors) {
                        var matches = target.methods.stream().filter(m -> selector.equals(m.name) || selector.equals(m.name + m.desc)).toList();
                        require(matches.size() == 1, mixin.name + "." + handler.name + ": expected one declared target for "
                                + selector + ", found " + matches.size());
                        for (var method : matches) checkHandler(mixin.name, handler, injection, method);
                    }
                }
            }
        }
    }

    private static void checkHandler(String owner, MethodNode handler, AnnotationNode injection, MethodNode method) {
        String label = owner + "." + handler.name + " -> " + method.name + method.desc;
        // Redirect permits a static handler in an instance method when it needs no target receiver.
        require(injection.desc.equals(REDIRECT)
                        ? isStatic(handler.access) || !isStatic(method.access)
                        : isStatic(handler.access) == isStatic(method.access),
                label + ": static/instance mismatch");
        Type[] actual = Type.getArgumentTypes(handler.desc);
        Type[] args = Type.getArgumentTypes(method.desc);
        Type result = Type.getReturnType(method.desc);
        if (injection.desc.equals(INJECT)) {
            Type callback = Type.getObjectType(result.equals(Type.VOID_TYPE)
                    ? "org/spongepowered/asm/mixin/injection/callback/CallbackInfo"
                    : "org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable");
            var expected = new ArrayList<>(Arrays.asList(args));
            expected.add(callback);
            require(Arrays.equals(actual, expected.toArray(Type[]::new)) || Arrays.equals(actual, new Type[]{callback}),
                    label + ": incorrect Inject callback arguments " + handler.desc);
            require(Type.getReturnType(handler.desc).equals(Type.VOID_TYPE), label + ": Inject must return void");
        } else if (injection.desc.equals(MODIFY_RETURN)) {
            var expected = new ArrayList<Type>();
            expected.add(result);
            expected.addAll(Arrays.asList(args));
            require(Arrays.equals(actual, new Type[]{result}) || Arrays.equals(actual, expected.toArray(Type[]::new)),
                    label + ": incorrect ModifyReturnValue arguments");
            require(Type.getReturnType(handler.desc).equals(result), label + ": incorrect ModifyReturnValue return type");
        }
        Object atValue = value(injection, "at", List.of());
        var points = atValue instanceof AnnotationNode node ? List.of(node) : (List<?>) atValue;
        for (Object point : points) {
            var at = (AnnotationNode) point;
            String kind = (String) value(at, "value", "");
            if (!kind.equals("INVOKE")) {
                require(List.of("HEAD", "TAIL", "RETURN").contains(kind), label + ": unsupported injection point " + kind);
                continue;
            }
            String selector = (String) value(at, "target", "");
            var calls = new ArrayList<MethodInsnNode>();
            for (var insn : method.instructions) {
                if (insn instanceof MethodInsnNode call && selector.equals("L" + call.owner + ";" + call.name + call.desc)) {
                    calls.add(call);
                }
            }
            int ordinal = (Integer) value(at, "ordinal", -1);
            require(ordinal >= 0 ? calls.size() > ordinal : !calls.isEmpty(), label + ": missing invocation " + selector + " ordinal " + ordinal);
            if (injection.desc.equals(REDIRECT) && !calls.isEmpty()) {
                var call = calls.get(0);
                var expected = new ArrayList<Type>();
                if (call.getOpcode() != Opcodes.INVOKESTATIC) expected.add(Type.getObjectType(call.owner));
                expected.addAll(Arrays.asList(Type.getArgumentTypes(call.desc)));
                require(Arrays.equals(actual, expected.toArray(Type[]::new))
                                && Type.getReturnType(handler.desc).equals(Type.getReturnType(call.desc)),
                        label + ": incorrect Redirect signature " + handler.desc);
            }
        }
    }
}
