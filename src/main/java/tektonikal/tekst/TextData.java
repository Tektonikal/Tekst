package tektonikal.tekst;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
//? if >= 26.4
//import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.font.glyphs.BakedSheetGlyph;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;

public final class TextData {
    public interface Holder {
        TextData tekst$data();
    }

    private boolean boundsKnown;
    private @Nullable ScreenRectangle bounds;
    private @Nullable Matrix3x2f boundsPose;
    private @Nullable ScreenRectangle transformedBounds;

    private Run @Nullable [] runs;
    private Run @Nullable [] boldRuns;
    private boolean bold;
    private long since = Tekst.frameNanos, seen = Tekst.frameNanos;
    private @Nullable List<GlyphBaker.QuadPage> quadPages;
    private int evictions = -1;
    private long touched;

    private static final int PLACED_LIMIT = 8192;
    private static final IdentityHashMap<FormattedCharSequence, TextData> placed = new IdentityHashMap<>();
    private @Nullable FormattedCharSequence key;
    private @Nullable Font font;
    private float x, y, dx, dy;
    private int color, background, submitted;
    private boolean shadow, includeEmpty;
    private long used;
    private TextRenderable @Nullable [] layout;

    public static void place(Font.PreparedText prepared, Font font, FormattedCharSequence text, float x, float y, int color, boolean shadow, boolean includeEmpty, int background) {
        if (!((Object) prepared instanceof Holder holder) || !RenderSystem.isOnRenderThread()) {
            return;
        }
        TextData data = holder.tekst$data();
        if (data.font != null) {
            return;
        }
        data.font = font;
        data.key = text;
        data.x = x;
        data.y = y;
        data.color = color;
        data.background = background;
        data.shadow = shadow;
        data.includeEmpty = includeEmpty;
        data.layout = visit(prepared);
        TextData from = placed.get(text);
        if (from != null && from.font == font && from.color == color && from.background == background && from.shadow == shadow
                && from.includeEmpty == includeEmpty && from.layout != null) {
            data.follow(from);
        }
    }

    private void follow(TextData from) {
        float dx = this.x - (from.x - from.dx), dy = this.y - (from.y - from.dy);
        if (!sameLayout(from.layout, this.layout, dx, dy)) {
            return;
        }
        this.layout = from.layout;
        this.dx = dx;
        this.dy = dy;
        this.runs = copy(from.runs);
        this.boldRuns = copy(from.boldRuns);
        this.bold = from.bold;
        this.quadPages = from.quadPages == null ? null : new ArrayList<>(from.quadPages);
        this.since = from.since;
        this.seen = from.seen;
    }

    private static Run @Nullable [] copy(Run @Nullable [] runs) {
        return runs == null ? null : java.util.Arrays.stream(runs).map(Run::copy).toArray(Run[]::new);
    }

    private static boolean sameLayout(TextRenderable[] origin, TextRenderable[] moved, float dx, float dy) {
        if (origin.length != moved.length) {
            return false;
        }
        for (int i = 0; i < origin.length; i++) {
            if (!(origin[i] instanceof BakedSheetGlyph.GlyphInstance a) || !(moved[i] instanceof BakedSheetGlyph.GlyphInstance b)
                    || a.glyph() != b.glyph() || a.x() + dx != b.x() || a.y() + dy != b.y() || a.color() != b.color() || a.shadowColor() != b.shadowColor()
                    || a.boldOffset() != b.boldOffset() || a.shadowOffset() != b.shadowOffset() || (a.style() != b.style() && !a.style().equals(b.style()))) {
                return false;
            }
        }
        return true;
    }

    private void register() {
        this.used = Tekst.frameNanos;
        if (this.key != null && this.submitted != 0 && this.submitted != Tekst.frames) {
            if (placed.size() < PLACED_LIMIT) {
                placed.put(this.key, this);
            }
            this.key = null;
        }
        this.submitted = Tekst.frames;
    }

    static void sweep(long cutoff) {
        placed.values().removeIf(data -> data.used < cutoff);
    }

    static void forget() {
        placed.clear();
    }

    public @Nullable ScreenRectangle bounds(Font.PreparedText prepared, Operation<ScreenRectangle> original) {
        if (!this.boundsKnown) {
            this.bounds = original.call(prepared);
            this.boundsKnown = true;
        }
        return this.bounds;
    }

    //? if >= 1.21.11 {
    public ScreenRectangle transformedBounds(ScreenRectangle bounds, Matrix3x2fc pose, Operation<ScreenRectangle> original) {
    //?} else {
    /*public ScreenRectangle transformedBounds(ScreenRectangle bounds, Matrix3x2f pose, Operation<ScreenRectangle> original) {
    *///?}
        if (this.boundsPose == null || !this.boundsPose.equals(pose)) {
            this.transformedBounds = original.call(bounds, pose);
            this.boundsPose = new Matrix3x2f(pose);
        }
        return this.transformedBounds;
    }

    public static void submit(GuiRenderState state, GuiTextRenderState text) {
        Font.PreparedText prepared = text.ensurePrepared();
        TextData data = (Object) prepared instanceof Holder holder ? holder.tekst$data() : new TextData();
        data.checkQuadPages();
        data.register();
        if (data.runs == null) {
            data.runs = data.collectRuns(prepared, false);
        }
        Matrix3x2fc pose = data.dx == 0 && data.dy == 0 ? text.pose : new Matrix3x2f(text.pose).translate(data.dx, data.dy);
        if (Tekst.stringQuads && data.quadPages == null && Tekst.bakeTextColors && data.steady() && quadTimeLeft()) {
            data.runs = data.stringQuads(data.runs, false);
            data.boldRuns = data.boldRuns == null ? null : data.stringQuads(data.boldRuns, false);
        }
        Run[] runs = data.runs;
        if (data.bold && boldIsExact(pose) && (data.boldRuns != null || data.quadPages == null || quadTimeLeft())) {
            if (data.boldRuns == null) {
                Run[] boldRuns = data.collectRuns(prepared, true);
                data.boldRuns = data.quadPages != null ? data.stringQuads(boldRuns, false) : boldRuns;
            }
            runs = data.boldRuns;
        }
        for (Run run : runs) {
            state.addGlyphToCurrentLayer(new Element(pose, run, text.scissor));
        }
    }

    private Run[] stringQuads(Run[] runs, boolean world) {
        if (this.quadPages == null) {
            this.quadPages = new ArrayList<>(1);
        }
        long start = System.nanoTime();
        Run[] quads = GlyphBaker.stringQuads(runs, world, this.quadPages);
        quadNanos += System.nanoTime() - start;
        return quads;
    }

    private static int quadFrame;
    private static long quadNanos;

    private static boolean quadTimeLeft() {
        if (quadFrame != Tekst.frames) {
            quadFrame = Tekst.frames;
            quadNanos = 0;
        }
        return quadNanos < 1_000_000L;
    }

    private void checkQuadPages() {
        if (this.quadPages == null || (this.evictions == GlyphBaker.evictions && Tekst.frameNanos - this.touched < 250_000_000L)) {
            return;
        }
        this.evictions = GlyphBaker.evictions;
        this.touched = Tekst.frameNanos;
        for (GlyphBaker.QuadPage page : this.quadPages) {
            if (page.evicted) {
                this.quadPages = null;
                this.runs = this.boldRuns = null;
                //? if >= 26.2
                this.world = null;
                return;
            }
            page.used = Tekst.frameNanos;
        }
    }

    private boolean steady() {
        if (Tekst.frameNanos - this.seen > 250_000_000L) {
            this.since = Tekst.frameNanos;
        }
        this.seen = Tekst.frameNanos;
        return this.seen - this.since > 2_000_000_000L;
    }

    private static boolean boldIsExact(Matrix3x2fc pose) {
        float gui = (float) Minecraft.getInstance().getWindow().getGuiScale(), scale = pose.m00() * gui, x = pose.m20() * gui, y = pose.m21() * gui;
        return pose.m01() == 0 && pose.m10() == 0 && pose.m11() == pose.m00() && scale >= 1 && scale <= 4
                && scale == (int) scale && x == (int) x && y == (int) y;
    }

    //? if >= 26.2 {
    private TextRenderable @Nullable [] world;

    public static void visitWorld(Font.PreparedText prepared, Font.GlyphVisitor visitor, Operation<Void> original) {
        TextData data = Tekst.stringQuads && Tekst.bakeTextColors && RenderSystem.isOnRenderThread() && (Object) prepared instanceof Holder holder
                && holder.tekst$data().dx == 0 && holder.tekst$data().dy == 0 ? holder.tekst$data() : null;
        if (data != null) {
            data.checkQuadPages();
        }
        if (data != null && data.world == null && data.steady() && quadTimeLeft()) {
            data.world = java.util.Arrays.stream(data.stringQuads(data.collectRuns(prepared, false), true)).flatMap(run -> run.glyphs.stream()).toArray(TextRenderable[]::new);
        }
        if (data == null || data.world == null) {
            original.call(prepared, visitor);
            return;
        }
        for (TextRenderable renderable : data.world) {
            visitor.acceptRenderable(renderable);
        }
    }
    //?}

    private static TextRenderable[] visit(Font.PreparedText prepared) {
        List<TextRenderable> out = new ArrayList<>();
        prepared.visit(new Font.GlyphVisitor() {
            //? if >= 26.2 {
            @Override
            public void acceptRenderable(TextRenderable renderable) {
                out.add(renderable);
            }
            //?} else {
            /*@Override
            public void acceptGlyph(TextRenderable.Styled glyph) {
                out.add(glyph);
            }

            @Override
            public void acceptEffect(TextRenderable effect) {
                out.add(effect);
            }
            *///?}
        });
        return out.toArray(TextRenderable[]::new);
    }

    private Run[] collectRuns(Font.PreparedText prepared, boolean bakeBold) {
        if (this.layout == null) {
            this.layout = visit(prepared);
        }
        RunBuilder runs = new RunBuilder();
        for (TextRenderable renderable : this.layout) {
            if (renderable instanceof BakedSheetGlyph.GlyphInstance glyph && glyph.style().isBold()) {
                this.bold = true;
                TextRenderable baked = bakeBold ? GlyphBaker.bold(glyph) : null;
                renderable = baked == null ? renderable : baked;
            }
            runs.add(renderable);
        }
        return runs.build();
    }

    private record Element(Matrix3x2fc pose, Run run, @Nullable ScreenRectangle scissorArea) implements GuiElementRenderState {
        @Override
        public void buildVertices(VertexConsumer vertexConsumer) {
            this.run.build(this.pose, vertexConsumer);
        }

        @Override
        //? if >= 26.4 {
        /*public GuiPipeline pipeline() {
        *///?} else
        public RenderPipeline pipeline() {
            return this.run.pipeline;
        }

        @Override
        public TextureSetup textureSetup() {
            return this.run.setup();
        }

        @Override
        public @Nullable ScreenRectangle bounds() {
            return null;
        }
    }

    static final class RunBuilder {
        private final List<Run> runs = new ArrayList<>(2);
        private List<TextRenderable> glyphs;
        //? if >= 26.4 {
        /*private GuiPipeline pipeline;
        *///?} else
        private RenderPipeline pipeline;
        private GpuTextureView view;

        void add(TextRenderable renderable) {
            var pipeline = renderable.guiPipeline();
            GpuTextureView view = renderable.textureView();
            if (this.glyphs == null || pipeline != this.pipeline || view != this.view) {
                this.endRun();
                this.glyphs = new ArrayList<>();
                this.pipeline = pipeline;
                this.view = view;
            }
            this.glyphs.add(renderable);
        }

        void addRun(Run run) {
            this.endRun();
            this.runs.add(run);
        }

        void endRun() {
            if (this.glyphs != null) {
                this.runs.add(new Run(this.glyphs, this.pipeline, this.view));
                this.glyphs = null;
            }
        }

        Run[] build() {
            this.endRun();
            return this.runs.toArray(Run[]::new);
        }
    }

    public static final class Run {
        private static final ByteBufferBuilder SCRATCH = new ByteBufferBuilder(1 << 16);
        private static final MemoryStack STACK = MemoryStack.create();

        private final List<TextRenderable> glyphs;
        //? if >= 26.4 {
        /*final GuiPipeline pipeline;
        *///?} else
        final RenderPipeline pipeline;
        final GpuTextureView view;
        private TextureSetup setup;

        private @Nullable ByteBuffer mesh;
        private int vertexCount, epoch, uses, strikes, frame;
        private final Matrix3x2f meshPose = new Matrix3x2f();
        private final Matrix3x2f lastPose = new Matrix3x2f().zero();
        private boolean dynamic;

        //? if >= 26.4 {
        /*public Run(List<TextRenderable> glyphs, GuiPipeline pipeline, GpuTextureView view) {
        *///?} else
        public Run(List<TextRenderable> glyphs, RenderPipeline pipeline, GpuTextureView view) {
            this.glyphs = List.copyOf(glyphs);
            this.pipeline = pipeline;
            this.view = view;
        }

        public List<TextRenderable> glyphs() {
            return this.glyphs;
        }

        Run copy() {
            return new Run(this.glyphs, this.pipeline, this.view);
        }

        TextureSetup setup() {
            if (this.setup == null || this.setup.texure2() != Minecraft.getInstance().gameRenderer.lightmap()) {
                //? if >= 1.21.11 {
                this.setup = TextureSetup.singleTextureWithLightmap(this.view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                //?} else
                /*this.setup = TextureSetup.singleTextureWithLightmap(this.view);*/
            }
            return this.setup;
        }

        private static final @Nullable MethodHandle CAN_USE_INTRINSICS = writerMethod("canUseIntrinsics", MethodType.methodType(boolean.class));
        private static final @Nullable MethodHandle PUSH = writerMethod("push", MethodType.methodType(void.class, MemoryStack.class, long.class, int.class, VertexFormat.class));

        private static @Nullable MethodHandle writerMethod(String name, MethodType type) {
            for (String candidate : new String[]{"sodium$" + name, name}) {
                try {
                    return MethodHandles.lookup().findVirtual(VertexBufferWriter.class, candidate, type);
                } catch (ReflectiveOperationException ignored) {
                }
            }
            LoggerFactory.getLogger("Tekst").warn("Sodium has no VertexBufferWriter.{}: text meshes are off", name);
            return null;
        }

        void build(Matrix3x2fc pose, VertexConsumer out) {
            if (this.dynamic || !(out instanceof VertexBufferWriter writer) || !canUseIntrinsics(writer) || !this.meshReady(pose)) {
                this.render(pose, out, this.glyphs.size());
                return;
            }
            try (MemoryStack stack = STACK.push()) {
                PUSH.invokeExact(writer, stack, MemoryUtil.memAddress(this.mesh), this.vertexCount, this.format());
            } catch (Throwable e) {
                throw new IllegalStateException("Sodium's vertex writer failed", e);
            }
        }

        private static boolean canUseIntrinsics(VertexBufferWriter writer) {
            try {
                return PUSH != null && CAN_USE_INTRINSICS != null && (boolean) CAN_USE_INTRINSICS.invokeExact(writer);
            } catch (Throwable e) {
                throw new IllegalStateException("Sodium's vertex writer failed", e);
            }
        }

        private boolean meshReady(Matrix3x2fc pose) {
            boolean again = this.frame == Tekst.frames;
            this.frame = Tekst.frames;
            if (this.mesh != null && this.epoch == Tekst.epoch && this.meshPose.equals(pose)) {
                if (!this.shouldProbe() || this.probeMatches(pose)) {
                    return true;
                }
                if (++this.strikes >= 2) {
                    return this.giveUp();
                }
            } else if (again && !this.lastPose.equals(pose)) {
                return this.giveUp();
            } else {
                boolean stable = this.lastPose.equals(pose);
                this.lastPose.set(pose);
                if (!stable) {
                    return false;
                }
            }
            return this.captureMesh(pose);
        }

        private boolean shouldProbe() {
            int use = ++this.uses;
            return (use & (use - 1)) == 0 || (use & 63) == 0;
        }

        private boolean probeMatches(Matrix3x2fc pose) {
            try (MeshData probe = this.capture(pose, 1)) {
                if (probe == null || (probe.vertexBuffer().remaining() <= this.mesh.limit()
                        && probe.vertexBuffer().equals(this.mesh.duplicate().limit(probe.vertexBuffer().remaining())))) {
                    this.strikes = 0;
                    return true;
                }
            }
            return false;
        }

        private boolean captureMesh(Matrix3x2fc pose) {
            try (MeshData built = this.capture(pose, this.glyphs.size())) {
                if (built == null) {
                    return false;
                }
                ByteBuffer fresh = built.vertexBuffer();
                if (this.mesh == null || this.mesh.capacity() < fresh.remaining()) {
                    this.mesh = ByteBuffer.allocateDirect(fresh.remaining()).order(ByteOrder.nativeOrder());
                }
                this.mesh.clear().put(fresh.duplicate()).flip();
                this.vertexCount = built.drawState().vertexCount();
                this.meshPose.set(pose);
                this.epoch = Tekst.epoch;
                this.uses = 0;
                return true;
            }
        }

        private boolean giveUp() {
            this.dynamic = true;
            this.mesh = null;
            return false;
        }

        private @Nullable MeshData capture(Matrix3x2fc pose, int count) {
            //? if >= 26.2 {
            BufferBuilder capture = new BufferBuilder(SCRATCH, this.raw().getPrimitiveTopology(), this.format());
            //?} else
            /*BufferBuilder capture = new BufferBuilder(SCRATCH, this.pipeline.getVertexFormatMode(), this.format());*/
            this.render(pose, capture, count);
            return capture.build();
        }

        private void render(Matrix3x2fc pose, VertexConsumer out, int count) {
            Matrix4f matrix = new Matrix4f().mul(pose);
            for (int i = 0; i < count; i++) {
                this.glyphs.get(i).render(matrix, out, 15728880, true);
            }
        }

        private RenderPipeline raw() {
            return this.pipeline/*? if >= 26.4 {*//*.pipeline()*//*?}*/;
        }

        private VertexFormat format() {
            return /*? if >= 26.2 {*/this.raw().getVertexFormatBinding(0)/*?} else {*//*this.pipeline.getVertexFormat()*//*?}*/;
        }
    }
}
