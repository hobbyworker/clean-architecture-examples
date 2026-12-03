using System.Text.Json.Serialization;

namespace TodoApp.Data.Remote;

// The API models of spec/openapi.yaml, field for field. Only TodoMapper turns them into domain values.

/// <param name="Revision">
/// Given by the server. Null when an app sends the to-do, and then it is left out of the JSON.
/// </param>
internal sealed record TodoDto(
    string Id, string Title, bool IsDone, string UpdatedAt, bool Deleted, long? Revision = null);

internal sealed record PushDto(IReadOnlyList<TodoDto> Changes);

internal sealed record ChangesDto(IReadOnlyList<TodoDto> Changes, long LatestRevision);

/// <summary>
/// The JSON of those models, written at build time by the source generator (no reflection): camelCase names, and no
/// revision on a to-do the app sends. Reading is strict: a missing field, or a null where the API has none, is an
/// error.
/// </summary>
[JsonSourceGenerationOptions(
    PropertyNamingPolicy = JsonKnownNamingPolicy.CamelCase,
    DefaultIgnoreCondition = JsonIgnoreCondition.WhenWritingNull,
    RespectNullableAnnotations = true,
    RespectRequiredConstructorParameters = true)]
[JsonSerializable(typeof(PushDto))]
[JsonSerializable(typeof(ChangesDto))]
internal sealed partial class TodoJsonContext : JsonSerializerContext;
