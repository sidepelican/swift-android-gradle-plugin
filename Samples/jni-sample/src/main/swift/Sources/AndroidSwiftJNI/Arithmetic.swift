// JNI passes the environment and the Kotlin object before the two Java int arguments.
@c(Java_com_example_androidswiftapp_SwiftBridge_add)
public func addFromKotlin(
    _ environment: OpaquePointer?,
    _ receiver: OpaquePointer?,
    _ left: Int32,
    _ right: Int32
) -> Int32 {
    left &+ right
}
