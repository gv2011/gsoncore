/*
 * Copyright (C) 2016-2026 Vinz (https://github.com/gv2011)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.github.gv2011.gsoncore;

import static com.github.gv2011.util.CollectionUtils.pair;
import static com.github.gv2011.util.ex.Exceptions.call;
import static com.github.gv2011.util.ex.Exceptions.callWithCloseable;

import java.io.Reader;
import java.io.StringReader;
import java.io.Writer;
import java.math.BigDecimal;
import java.util.Iterator;

import com.github.gv2011.util.Pair;
import com.github.gv2011.util.XStream;
import com.github.gv2011.util.ex.ThrowingFunction;
import com.github.gv2011.util.json.Adapter;
import com.github.gv2011.util.json.JsonFactory;
import com.github.gv2011.util.json.JsonList;
import com.github.gv2011.util.json.JsonNode;
import com.github.gv2011.util.json.JsonObject;
import com.github.gv2011.util.json.JsonReader;
import com.github.gv2011.util.json.JsonWriter;

public final class GsoncoreAdapter implements Adapter{

  @Override
  public JsonWriter newJsonWriter(final Writer out, final boolean compact) {
    return new GsonWriter(out, compact ? "" : "  ");
  }

  @Override
  public JsonReader newJsonReader(final JsonFactory jf, final Reader in) {
	  return new GsonReader(jf, in);
  }

  @Override
  public JsonNode deserialize(final JsonFactory jf, final String json) {
    return callWithCloseable(()->new GsonReader(new StringReader(json)),
    	(ThrowingFunction<GsonReader,JsonNode>)r->deserialize(jf, r)
    );
  }

  @Override
  public boolean isCanonical() {
    return true;
  }

  private JsonNode deserialize(final JsonFactory jf, final GsonReader in) {
    return call(()->{
      switch (in.peek()) {
      case STRING:
        return jf.primitive(in.readStringRaw());
      case NUMBER:
        return jf.primitive(new BigDecimal(in.readStringRaw()));
      case BOOLEAN:
        return jf.primitive(in.readBooleanRaw());
      case NULL:
        in.readNullRaw();
        return jf.jsonNull();
      case BEGIN_ARRAY:
        in.readArrayStart();
        final JsonList list = XStream.fromIterator(new It(jf, in)).collect(jf.toJsonList());
        in.readArrayEnd();
        return list;
      case BEGIN_OBJECT:
        in.readObjectStart();
        final JsonObject obj = XStream.fromIterator(new Itm(jf, in)).collect(jf.toJsonObject());
        in.readObjectEnd();
        return obj;
      case NAME:
      case END_DOCUMENT:
      case END_OBJECT:
      case END_ARRAY:
      default:
        throw new IllegalArgumentException();
      }
    });
  }


  private final class It implements Iterator<JsonNode> {
    private final GsonReader in;
    private final JsonFactory jf;

    private It(final JsonFactory jf, final GsonReader in) {
        this.jf = jf;
        this.in = in;
    }

    @Override
    public boolean hasNext() {
        return call(in::hasNext);
    }

    @Override
    public JsonNode next() {
        return deserialize(jf, in);
    }
  }


  private final class Itm implements Iterator<Pair<String,JsonNode>> {
    private final GsonReader in;
    private final JsonFactory jf;

    private Itm(final JsonFactory jf, final GsonReader in) {
        this.jf = jf;
        this.in = in;
    }

    @Override
    public boolean hasNext() {
        return call(in::hasNext);
    }

    @Override
    public Pair<String,JsonNode> next() {
        final String key = in.readName();
        final JsonNode value = deserialize(jf, in);
        return pair(key, value);
    }
  }
}
