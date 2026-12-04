package ro.kooshmeen.questar.ar

import com.google.android.filament.Engine
import com.google.ar.core.Anchor
import com.google.ar.core.Session
import io.github.sceneview.ar.node.CloudAnchorNode
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

private const val HINT_ANCHOR_TTL_DAYS = 365

class AnchorManager {
    suspend fun hostAnchor(engine: Engine, session: Session, anchor: Anchor): Result<String> =
        suspendCancellableCoroutine { cont ->
            val node = CloudAnchorNode(engine = engine, anchor = anchor)
            val future = node.host(session, ttlDays = HINT_ANCHOR_TTL_DAYS) { cloudAnchorId, state ->
                if (cloudAnchorId != null && !state.isError) {
                    cont.resume(Result.success(cloudAnchorId))
                } else {
                    cont.resume(Result.failure(IllegalStateException("Cloud anchor hosting failed: $state")))
                }
            }
            cont.invokeOnCancellation { future.cancel() }
        }

    suspend fun resolveAnchor(engine: Engine, session: Session, cloudAnchorId: String): Result<Anchor> =
        suspendCancellableCoroutine { cont ->
            val future = CloudAnchorNode.resolve(engine, session, cloudAnchorId) { state, node ->
                if (node != null && !state.isError) {
                    cont.resume(Result.success(node.anchor))
                } else {
                    cont.resume(Result.failure(IllegalStateException("Cloud anchor resolve failed: $state")))
                }
            }
            cont.invokeOnCancellation { future.cancel() }
        }
}
