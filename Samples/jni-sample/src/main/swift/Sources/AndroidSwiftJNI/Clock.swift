#if canImport(FoundationEssentials)
import FoundationEssentials
#else
import Foundation
#endif

@c(Java_com_example_androidswiftapp_SwiftBridge_currentUnixTimestamp)
public func currentUnixTimestampFromKotlin(
    _ environment: OpaquePointer?,
    _ receiver: OpaquePointer?
) -> Int64 {
    Int64(Date().timeIntervalSince1970.rounded(.down))
}
