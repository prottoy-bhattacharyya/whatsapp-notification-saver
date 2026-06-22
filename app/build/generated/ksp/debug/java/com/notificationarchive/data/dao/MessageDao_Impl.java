package com.notificationarchive.data.dao;

import android.database.Cursor;
import androidx.annotation.NonNull;
import androidx.paging.PagingSource;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.paging.LimitOffsetPagingSource;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.notificationarchive.data.entity.WhatsAppMessage;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Integer;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class MessageDao_Impl implements MessageDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<WhatsAppMessage> __insertionAdapterOfWhatsAppMessage;

  public MessageDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfWhatsAppMessage = new EntityInsertionAdapter<WhatsAppMessage>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR IGNORE INTO `whatsapp_messages` (`id`,`senderName`,`messageText`,`timestamp`,`ingestedAt`) VALUES (nullif(?, 0),?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final WhatsAppMessage entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getSenderName());
        statement.bindString(3, entity.getMessageText());
        statement.bindLong(4, entity.getTimestamp());
        statement.bindLong(5, entity.getIngestedAt());
      }
    };
  }

  @Override
  public Object insert(final WhatsAppMessage message,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfWhatsAppMessage.insert(message);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertAll(final List<WhatsAppMessage> messages,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfWhatsAppMessage.insert(messages);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public PagingSource<Integer, WhatsAppMessage> getAllMessagesPaged() {
    final String _sql = "SELECT * FROM whatsapp_messages ORDER BY timestamp DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return new LimitOffsetPagingSource<WhatsAppMessage>(_statement, __db, "whatsapp_messages") {
      @Override
      @NonNull
      protected List<WhatsAppMessage> convertRows(@NonNull final Cursor cursor) {
        final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(cursor, "id");
        final int _cursorIndexOfSenderName = CursorUtil.getColumnIndexOrThrow(cursor, "senderName");
        final int _cursorIndexOfMessageText = CursorUtil.getColumnIndexOrThrow(cursor, "messageText");
        final int _cursorIndexOfTimestamp = CursorUtil.getColumnIndexOrThrow(cursor, "timestamp");
        final int _cursorIndexOfIngestedAt = CursorUtil.getColumnIndexOrThrow(cursor, "ingestedAt");
        final List<WhatsAppMessage> _result = new ArrayList<WhatsAppMessage>(cursor.getCount());
        while (cursor.moveToNext()) {
          final WhatsAppMessage _item;
          final long _tmpId;
          _tmpId = cursor.getLong(_cursorIndexOfId);
          final String _tmpSenderName;
          _tmpSenderName = cursor.getString(_cursorIndexOfSenderName);
          final String _tmpMessageText;
          _tmpMessageText = cursor.getString(_cursorIndexOfMessageText);
          final long _tmpTimestamp;
          _tmpTimestamp = cursor.getLong(_cursorIndexOfTimestamp);
          final long _tmpIngestedAt;
          _tmpIngestedAt = cursor.getLong(_cursorIndexOfIngestedAt);
          _item = new WhatsAppMessage(_tmpId,_tmpSenderName,_tmpMessageText,_tmpTimestamp,_tmpIngestedAt);
          _result.add(_item);
        }
        return _result;
      }
    };
  }

  @Override
  public PagingSource<Integer, WhatsAppMessage> searchMessagesPaged(final String query) {
    final String _sql = "SELECT * FROM whatsapp_messages WHERE senderName LIKE '%' || ? || '%' OR messageText LIKE '%' || ? || '%' ORDER BY timestamp DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindString(_argIndex, query);
    _argIndex = 2;
    _statement.bindString(_argIndex, query);
    return new LimitOffsetPagingSource<WhatsAppMessage>(_statement, __db, "whatsapp_messages") {
      @Override
      @NonNull
      protected List<WhatsAppMessage> convertRows(@NonNull final Cursor cursor) {
        final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(cursor, "id");
        final int _cursorIndexOfSenderName = CursorUtil.getColumnIndexOrThrow(cursor, "senderName");
        final int _cursorIndexOfMessageText = CursorUtil.getColumnIndexOrThrow(cursor, "messageText");
        final int _cursorIndexOfTimestamp = CursorUtil.getColumnIndexOrThrow(cursor, "timestamp");
        final int _cursorIndexOfIngestedAt = CursorUtil.getColumnIndexOrThrow(cursor, "ingestedAt");
        final List<WhatsAppMessage> _result = new ArrayList<WhatsAppMessage>(cursor.getCount());
        while (cursor.moveToNext()) {
          final WhatsAppMessage _item;
          final long _tmpId;
          _tmpId = cursor.getLong(_cursorIndexOfId);
          final String _tmpSenderName;
          _tmpSenderName = cursor.getString(_cursorIndexOfSenderName);
          final String _tmpMessageText;
          _tmpMessageText = cursor.getString(_cursorIndexOfMessageText);
          final long _tmpTimestamp;
          _tmpTimestamp = cursor.getLong(_cursorIndexOfTimestamp);
          final long _tmpIngestedAt;
          _tmpIngestedAt = cursor.getLong(_cursorIndexOfIngestedAt);
          _item = new WhatsAppMessage(_tmpId,_tmpSenderName,_tmpMessageText,_tmpTimestamp,_tmpIngestedAt);
          _result.add(_item);
        }
        return _result;
      }
    };
  }

  @Override
  public Flow<Integer> getMessageCount() {
    final String _sql = "SELECT COUNT(*) FROM whatsapp_messages";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"whatsapp_messages"}, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final Integer _result;
          if (_cursor.moveToFirst()) {
            final int _tmp;
            _tmp = _cursor.getInt(0);
            _result = _tmp;
          } else {
            _result = 0;
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<Integer> getSearchMessageCount(final String query) {
    final String _sql = "SELECT COUNT(*) FROM whatsapp_messages WHERE senderName LIKE '%' || ? || '%' OR messageText LIKE '%' || ? || '%'";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindString(_argIndex, query);
    _argIndex = 2;
    _statement.bindString(_argIndex, query);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"whatsapp_messages"}, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final Integer _result;
          if (_cursor.moveToFirst()) {
            final int _tmp;
            _tmp = _cursor.getInt(0);
            _result = _tmp;
          } else {
            _result = 0;
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
