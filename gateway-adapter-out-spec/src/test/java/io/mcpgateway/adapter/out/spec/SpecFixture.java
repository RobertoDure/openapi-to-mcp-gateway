package io.mcpgateway.adapter.out.spec;

/** A compact OpenAPI 3.0 document that exercises the tricky constructs. */
final class SpecFixture {

  private SpecFixture() {}

  static String petstore() {
    return """
    {
      "openapi": "3.0.3",
      "info": {"title": "Petstore", "version": "1.0.0"},
      "servers": [{"url": "https://api.example.test/v1"}],
      "security": [{"oauth": ["pets:read"]}],
      "components": {
        "schemas": {
          "Pet": {
            "type": "object",
            "required": ["id"],
            "properties": {
              "id": {"type": "string"},
              "name": {"type": "string", "description": "Pet name"}
            }
          },
          "NewPet": {
            "allOf": [
              {"$ref": "#/components/schemas/Pet"},
              {"type": "object", "properties": {"age": {"type": "integer", "nullable": true}}}
            ]
          },
          "Choice": {
            "oneOf": [{"type": "string"}, {"type": "integer"}]
          }
        },
        "securitySchemes": {
          "oauth": {"type": "oauth2", "flows": {}}
        },
        "parameters": {
          "PetId": {"name": "petId", "in": "path", "required": true, "schema": {"type": "string"}}
        }
      },
      "paths": {
        "/pets/{petId}": {
          "get": {
            "operationId": "getPet",
            "tags": ["pets"],
            "parameters": [
              {"$ref": "#/components/parameters/PetId"},
              {"name": "Authorization", "in": "header", "required": false, "schema": {"type": "string"}}
            ],
            "responses": {
              "200": {"description": "ok", "content": {"application/json": {"schema": {"$ref": "#/components/schemas/Pet"}}}}
            }
          },
          "delete": {
            "operationId": "deletePet",
            "deprecated": true,
            "parameters": [{"$ref": "#/components/parameters/PetId"}],
            "responses": {"204": {"description": "gone"}}
          }
        },
        "/pets": {
          "post": {
            "operationId": "createPet",
            "tags": ["pets"],
            "security": [{"oauth": ["pets:write"]}],
            "requestBody": {
              "content": {"application/json": {"schema": {"$ref": "#/components/schemas/NewPet"}}}
            },
            "responses": {"201": {"description": "created"}}
          }
        }
      }
    }
    """;
  }
}
