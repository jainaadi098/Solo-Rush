package com.jainaadi098.solorush.render

import android.content.Context
import android.content.res.AssetManager
import android.util.Log
import android.view.Choreographer
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.filament.Camera
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.LightManager
import com.google.android.filament.Renderer
import com.google.android.filament.Scene
import com.google.android.filament.SwapChain
import com.google.android.filament.View
import com.google.android.filament.Viewport
import com.google.android.filament.android.UiHelper
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.FilamentAsset
import com.google.android.filament.gltfio.FilamentInstance
import com.google.android.filament.gltfio.ResourceLoader
import com.google.android.filament.gltfio.UbershaderProvider
import com.google.android.filament.utils.Utils
import com.jainaadi098.solorush.core.Projection3D
import com.jainaadi098.solorush.game.EnemyType
import com.jainaadi098.solorush.game.ProjectedEnemy
import java.nio.ByteBuffer
import kotlin.math.sin

/**
 * Translucent Filament-powered 3D overlay that loads solo_rush_interceptor_drone.glb
 * once via instancing, applies offline studio IBL reflections + HDR cyan bloom, and
 * positions drones in camera-anchored view space over CameraX PreviewView.
 */
class DroneArRenderer(context: Context) {

    private val appContext = context.applicationContext

    private val engine: Engine
    private val renderer: Renderer
    private val scene: Scene
    private val view: View
    private val camera: Camera
    private val cameraEntity: Int
    private val keyLightEntity: Int
    private val rimLightEntity: Int
    private val ibl: ProceduralIbl
    private val uiHelper: UiHelper

    private val materialProvider: UbershaderProvider
    private val assetLoader: AssetLoader
    private val resourceLoader: ResourceLoader
    private val droneAsset: FilamentAsset?
    private val droneInstances = arrayOfNulls<FilamentInstance>(MAX_INSTANCES)
    private val activeSlots = BooleanArray(MAX_INSTANCES)
    private val transformBuffer = FloatArray(16)

    private var swapChain: SwapChain? = null
    private var viewportWidth = 1920
    private var viewportHeight = 1080
    private var latestDrones: List<ProjectedEnemy> = emptyList()
    private var shakeOffsetX = 0f
    private var shakeOffsetY = 0f

    private val choreographer = Choreographer.getInstance()
    private var isRunning = false
    private var isDestroyed = false

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!isRunning || isDestroyed) return
            choreographer.postFrameCallback(this)

            val sc = swapChain ?: return
            if (!uiHelper.isReadyToRender) return

            updateDroneTransforms()
            if (renderer.beginFrame(sc, frameTimeNanos)) {
                renderer.render(view)
                renderer.endFrame()
            }
        }
    }

    init {
        Utils.init()

        engine = Engine.create()
        renderer = engine.createRenderer()
        scene = engine.createScene()

        // Transparent clear so CameraX PreviewView shows cleanly underneath
        renderer.clearOptions = renderer.clearOptions.apply {
            clear = true
            clearColor = floatArrayOf(0f, 0f, 0f, 0f)
        }
        scene.skybox = null

        // Offline procedural studio IBL reflections (brushed silver hull)
        Log.d(TAG, "init: creating ProceduralIbl")
        ibl = ProceduralIblFactory.create(engine)
        scene.indirectLight = ibl.indirectLight
        Log.d(TAG, "init: ProceduralIbl attached")

        // Primary cool-white directional key light for crisp metallic glints
        keyLightEntity = EntityManager.get().create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(0.95f, 0.98f, 1.0f)
            .intensity(78000f)
            .direction(-0.35f, -0.78f, -0.52f)
            .castShadows(false)
            .build(engine, keyLightEntity)
        scene.addEntity(keyLightEntity)

        // Subtle cyan rim directional light matching the Dark Tactical Neon aesthetic
        rimLightEntity = EntityManager.get().create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(0.0f, 0.92f, 1.0f)
            .intensity(24000f)
            .direction(0.75f, 0.25f, 0.60f)
            .castShadows(false)
            .build(engine, rimLightEntity)
        scene.addEntity(rimLightEntity)

        // Camera fixed at origin looking down -Z (camera-only anchoring, lying-down safe)
        cameraEntity = EntityManager.get().create()
        camera = engine.createCamera(cameraEntity).apply {
            lookAt(
                0.0, 0.0, 0.0,
                0.0, 0.0, -1.0,
                0.0, 1.0, 0.0
            )
            setProjection(
                Projection3D.DEFAULT_HORIZONTAL_FOV_DEG.toDouble(),
                16.0 / 9.0,
                0.15,
                60.0,
                Camera.Fov.HORIZONTAL
            )
        }

        view = engine.createView().apply {
            this.scene = this@DroneArRenderer.scene
            this.camera = this@DroneArRenderer.camera
            this.blendMode = View.BlendMode.TRANSLUCENT
            this.antiAliasing = View.AntiAliasing.FXAA
            this.setShadowingEnabled(false)

            // HDR buffer + Bloom so KHR_materials_emissive_strength = 4.0 cyan rings glow
            this.renderQuality = this.renderQuality.apply {
                hdrColorBuffer = View.QualityLevel.MEDIUM
            }
            this.bloomOptions = this.bloomOptions.apply {
                enabled = true
                strength = 0.30f
                resolution = 360
                levels = 6
                threshold = true
            }
            // Adaptive resolution safeguard for 3-4 drones on Realme 8 5G
            this.dynamicResolutionOptions = this.dynamicResolutionOptions.apply {
                enabled = true
                minScale = 0.65f
                maxScale = 1.0f
                quality = View.QualityLevel.MEDIUM
            }
        }

        materialProvider = UbershaderProvider(engine)
        assetLoader = AssetLoader(engine, materialProvider, EntityManager.get())
        resourceLoader = ResourceLoader(engine)

        Log.d(TAG, "init: loading instanced GLB asset")
        droneAsset = loadInstancedDroneAsset()
        Log.d(TAG, "init: GLB asset loaded=${droneAsset != null}")

        uiHelper = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK).apply {
            isOpaque = false
            renderCallback = object : UiHelper.RendererCallback {
                override fun onNativeWindowChanged(surface: Surface) {
                    if (isDestroyed) return
                    swapChain?.let { engine.destroySwapChain(it) }
                    swapChain = engine.createSwapChain(surface)
                }

                override fun onDetachedFromSurface() {
                    swapChain?.let {
                        engine.destroySwapChain(it)
                        engine.flushAndWait()
                    }
                    swapChain = null
                }

                override fun onResized(width: Int, height: Int) {
                    if (isDestroyed || width <= 0 || height <= 0) return
                    viewportWidth = width
                    viewportHeight = height
                    view.viewport = Viewport(0, 0, width, height)
                    val aspect = width.toDouble() / height.toDouble()
                    camera.setProjection(
                        Projection3D.DEFAULT_HORIZONTAL_FOV_DEG.toDouble(),
                        aspect,
                        0.15,
                        60.0,
                        Camera.Fov.HORIZONTAL
                    )
                }
            }
        }
    }

    private fun loadInstancedDroneAsset(): FilamentAsset? {
        return try {
            val bytes = appContext.assets.open(DRONE_ASSET_PATH, AssetManager.ACCESS_BUFFER)
                .use { it.readBytes() }
            val buffer = ByteBuffer.allocateDirect(bytes.size).apply {
                put(bytes)
                flip()
            }
            val asset = assetLoader.createInstancedAsset(buffer, droneInstances) ?: return null
            resourceLoader.loadResources(asset)
            asset.releaseSourceData()
            asset
        } catch (t: Throwable) {
            t.printStackTrace()
            null
        }
    }

    fun attachTo(textureView: TextureView) {
        textureView.isOpaque = false
        uiHelper.attachTo(textureView)
    }

    fun updateSceneState(drones: List<ProjectedEnemy>, shakeX: Float, shakeY: Float) {
        latestDrones = drones
        shakeOffsetX = shakeX
        shakeOffsetY = shakeY
    }

    fun start() {
        if (isDestroyed || isRunning) return
        isRunning = true
        choreographer.postFrameCallback(frameCallback)
    }

    fun stop() {
        isRunning = false
        choreographer.removeFrameCallback(frameCallback)
    }

    private fun updateDroneTransforms() {
        val drones = latestDrones
        val tm = engine.transformManager
        val count = drones.size.coerceAtMost(MAX_INSTANCES)

        // Subtle camera shake in view space so 3D drones and HUD stay synchronized
        val shakeViewX = (shakeOffsetX / viewportWidth.coerceAtLeast(1)) * 0.08f
        val shakeViewY = -(shakeOffsetY / viewportHeight.coerceAtLeast(1)) * 0.08f
        camera.lookAt(
            shakeViewX.toDouble(), shakeViewY.toDouble(), 0.0,
            shakeViewX.toDouble(), shakeViewY.toDouble(), -1.0,
            0.0, 1.0, 0.0
        )

        for (i in 0 until MAX_INSTANCES) {
            val inst = droneInstances[i] ?: continue
            val shouldRender = i < count && drones[i].projected.isInFront && drones[i].enemy.spawnScale > 0.02f

            if (shouldRender) {
                val item = drones[i]
                val enemy = item.enemy
                if (!activeSlots[i]) {
                    scene.addEntities(inst.entities)
                    activeSlots[i] = true
                }

                // Scale slightly by archetype while keeping Scout Drone at exact 1.000x GLB bounds
                val archetypeScale = when (enemy.type) {
                    EnemyType.HEAVY_BOT -> 1.18f
                    EnemyType.POPUP_TARGET -> 0.86f
                    EnemyType.SCOUT_DRONE -> 1.0f
                }
                val hitPunch = if (enemy.hitFlashSec > 0f) 1.05f else 1.0f
                val telegraphPulse = if (enemy.isTelegraphing) {
                    1.0f + sin(enemy.ageSec * 22f) * 0.035f
                } else 1.0f
                val finalScale = enemy.spawnScale * archetypeScale * hitPunch * telegraphPulse

                val root = inst.root
                if (tm.hasComponent(root)) {
                    val ti = tm.getInstance(root)
                    item.droneBasis.writeColumnMajorMatrix(
                        out = transformBuffer,
                        scaleX = finalScale,
                        scaleY = finalScale,
                        scaleZ = finalScale
                    )
                    tm.setTransform(ti, transformBuffer)
                }
            } else {
                if (activeSlots[i]) {
                    scene.removeEntities(inst.entities)
                    activeSlots[i] = false
                }
            }
        }
    }

    fun destroy() {
        if (isDestroyed) return
        isDestroyed = true
        stop()
        uiHelper.detach()

        swapChain?.let {
            engine.destroySwapChain(it)
            swapChain = null
        }

        for (i in 0 until MAX_INSTANCES) {
            val inst = droneInstances[i]
            if (inst != null && activeSlots[i]) {
                scene.removeEntities(inst.entities)
                activeSlots[i] = false
            }
        }

        droneAsset?.let { assetLoader.destroyAsset(it) }
        resourceLoader.destroy()
        assetLoader.destroy()
        materialProvider.destroyMaterials()

        scene.removeEntity(keyLightEntity)
        engine.destroyEntity(keyLightEntity)
        EntityManager.get().destroy(keyLightEntity)

        scene.removeEntity(rimLightEntity)
        engine.destroyEntity(rimLightEntity)
        EntityManager.get().destroy(rimLightEntity)

        ibl.destroy(engine)

        engine.destroyRenderer(renderer)
        engine.destroyView(view)
        engine.destroyScene(scene)
        engine.destroyCameraComponent(cameraEntity)
        EntityManager.get().destroy(cameraEntity)
        engine.destroy()
    }

    companion object {
        private const val TAG = "DroneArRenderer"
        const val DRONE_ASSET_PATH = "models/solo_rush_interceptor_drone.glb"
        private const val MAX_INSTANCES = 12
    }
}

@Composable
fun DroneArRendererView(
    drones: List<ProjectedEnemy>,
    shakeX: Float,
    shakeY: Float,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val renderer = remember(context) { DroneArRenderer(context) }
    val latestDrones = rememberUpdatedState(drones)

    renderer.updateSceneState(latestDrones.value, shakeX, shakeY)

    val textureView = remember(context) {
        TextureView(context).apply {
            isOpaque = false
        }
    }

    DisposableEffect(renderer, textureView, lifecycleOwner) {
        renderer.attachTo(textureView)
        renderer.start()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> renderer.stop()
                Lifecycle.Event.ON_RESUME -> renderer.start()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            renderer.stop()
            renderer.destroy()
        }
    }

    AndroidView(
        factory = { textureView },
        modifier = modifier.fillMaxSize()
    )
}
